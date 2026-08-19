package com.nextdocs.backend.document.service;

import com.nextdocs.backend.document.dto.FolderCreateRequest;
import com.nextdocs.backend.document.dto.FolderUpdateRequest;
import com.nextdocs.backend.document.entity.Document;
import com.nextdocs.backend.document.entity.DocumentSpace;
import com.nextdocs.backend.document.entity.Folder;
import com.nextdocs.backend.document.repository.DocumentRepository;
import com.nextdocs.backend.document.repository.DocumentShareRepository;
import com.nextdocs.backend.document.repository.DocumentSpaceRepository;
import com.nextdocs.backend.document.repository.FavoriteRepository;
import com.nextdocs.backend.document.repository.FolderRepository;
import com.nextdocs.backend.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class FolderServiceImpl implements FolderService {

    private final FolderRepository folderRepository;
    private final DocumentSpaceRepository documentSpaceRepository;
    private final DocumentSpaceService documentSpaceService;
    private final DocumentRepository documentRepository;
    private final DocumentShareRepository documentShareRepository;
    private final FavoriteRepository favoriteRepository;
    private final StorageService storageService;

    @Override
    public Folder createFolder(FolderCreateRequest request, User currentUser) {
        Folder parentFolder = null;
        DocumentSpace space;

        if (request.getParentFolderId() != null) {
            parentFolder = folderRepository.findById(request.getParentFolderId())
                    .orElseThrow(() -> new RuntimeException("Dossier parent introuvable"));

            if (!canAccessSpace(parentFolder.getDocumentSpace(), currentUser)) {
                throw new RuntimeException("Accès refusé au dossier parent.");
            }

            space = parentFolder.getDocumentSpace();
        } else if (request.getDocumentSpaceId() != null) {
            space = documentSpaceRepository.findById(request.getDocumentSpaceId())
                    .orElseThrow(() -> new RuntimeException("Espace documentaire introuvable"));

            if (!canAccessSpace(space, currentUser)) {
                throw new RuntimeException("Accès refusé à cet espace documentaire.");
            }
        } else if (request.getTeamId() != null) {
            space = resolveTeamSpace(request.getTeamId(), currentUser);
        } else {
            space = documentSpaceService.getOrCreatePersonalSpace(currentUser.getId());
        }

        Folder folder = Folder.builder()
                .name(request.getName())
                .description(request.getDescription())
                .documentSpace(space)
                .parentFolder(parentFolder)
                .build();

        return folderRepository.save(folder);
    }

    @Override
    public Folder updateFolder(UUID id, FolderUpdateRequest request, User currentUser) {
        Folder folder = folderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Dossier introuvable"));
        if (!canAccessSpace(folder.getDocumentSpace(), currentUser)) {
            throw new RuntimeException("Vous n'êtes pas autorisé à modifier ce dossier.");
        }
        folder.setName(request.getName());
        folder.setDescription(request.getDescription());
        return folderRepository.save(folder);
    }

    // ✅ Tâche 2 : Suppression récursive en cascade
    @Override
    public void deleteFolder(UUID id, User currentUser) {
        Folder folder = folderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Dossier introuvable"));
        if (!canAccessSpace(folder.getDocumentSpace(), currentUser)) {
            throw new RuntimeException("Accès refusé.");
        }
        deleteFolderRecursive(folder);
    }

    private void deleteFolderRecursive(Folder folder) {
        // 1. Supprimer récursivement tous les sous-dossiers
        List<Folder> children = folderRepository.findAllByParentFolderId(folder.getId());
        for (Folder child : children) {
            deleteFolderRecursive(child);
        }

        // 2. Supprimer tous les documents du dossier (MinIO + DB)
        List<Document> documents = documentRepository.findAllByFolderId(folder.getId());
        for (Document doc : documents) {
            try {
                storageService.deleteFile(doc.getStoragePath());
            } catch (Exception e) {
                log.warn("Impossible de supprimer le fichier MinIO {} : {}", doc.getStoragePath(), e.getMessage());
            }
            favoriteRepository.deleteAllByDocumentId(doc.getId());
            documentShareRepository.deleteAllByDocumentId(doc.getId());
            documentRepository.delete(doc);
        }

        // 3. Supprimer le dossier lui-même
        folderRepository.delete(folder);
    }

    @Override
    public List<Folder> getRootFolders(User currentUser) {
        DocumentSpace space = documentSpaceService.getOrCreatePersonalSpace(currentUser.getId());
        return folderRepository.findAllByDocumentSpaceIdAndParentFolderIsNullOrderByNameAsc(space.getId());
    }

    @Override
    public List<Folder> getRootFoldersByTeam(UUID teamId, User user) {
        DocumentSpace space = resolveTeamSpace(teamId, user);
        return folderRepository.findAllByDocumentSpaceIdAndParentFolderIsNullOrderByNameAsc(space.getId());
    }

    @Override
    public List<Folder> getChildFolders(UUID id, User currentUser) {
        Folder parentFolder = folderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Dossier introuvable"));

        if (!canAccessSpace(parentFolder.getDocumentSpace(), currentUser)) {
            throw new RuntimeException("Accès refusé.");
        }

        return folderRepository.findAllByParentFolderIdOrderByNameAsc(id);
    }

    @Override
    public Folder getFolderById(UUID id, User currentUser) {
        Folder folder = folderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Dossier introuvable"));
        if (!canAccessSpace(folder.getDocumentSpace(), currentUser)) {
            throw new RuntimeException("Accès refusé.");
        }
        return folder;
    }

    private boolean canAccessSpace(DocumentSpace space, User user) {
        if (space == null) return false;
        if (user.getRole().getName().name().equals("ADMIN")) return true;
        if (space.getUser() != null && space.getUser().getId().equals(user.getId())) return true;
        return space.getTeam() != null
                && user.getTeam() != null
                && space.getTeam().getId().equals(user.getTeam().getId());
    }

    private DocumentSpace resolveTeamSpace(UUID teamId, User currentUser) {
        boolean isAdmin = currentUser.getRole().getName().name().equals("ADMIN");
        boolean isSameTeam = currentUser.getTeam() != null && currentUser.getTeam().getId().equals(teamId);

        if (!isAdmin && !isSameTeam) {
            throw new RuntimeException("Accès refusé : vous n'appartenez pas à cette équipe.");
        }

        return documentSpaceService.getOrCreateTeamSpace(teamId);
    }
}
