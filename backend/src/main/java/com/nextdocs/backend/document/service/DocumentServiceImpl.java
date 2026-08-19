package com.nextdocs.backend.document.service;

import com.nextdocs.backend.document.dto.DocumentResponse;
import com.nextdocs.backend.document.dto.DocumentUploadRequest;
import com.nextdocs.backend.document.entity.Document;
import com.nextdocs.backend.document.entity.DocumentPermission;
import com.nextdocs.backend.document.entity.DocumentShare;
import com.nextdocs.backend.document.entity.DocumentSpace;
import com.nextdocs.backend.document.entity.DocumentStatus;
import com.nextdocs.backend.document.entity.Favorite;
import com.nextdocs.backend.document.repository.CategoryRepository;
import com.nextdocs.backend.document.repository.DocumentRepository;
import com.nextdocs.backend.document.repository.DocumentShareRepository;
import com.nextdocs.backend.document.repository.FavoriteRepository;
import com.nextdocs.backend.document.repository.FolderRepository;
import com.nextdocs.backend.user.entity.User;
import com.nextdocs.backend.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final FolderRepository folderRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final DocumentShareRepository documentShareRepository;
    private final FavoriteRepository favoriteRepository;
    private final StorageService storageService;
    private final DocumentSpaceService documentSpaceService;

    @Override
    public DocumentResponse uploadDocument(DocumentUploadRequest request, MultipartFile file, User currentUser) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Le fichier est obligatoire");
        }

        String objectName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
        storageService.uploadFile(file, objectName);

        var folder = folderRepository.findById(request.getFolderId())
                .orElseThrow(() -> new RuntimeException("Dossier introuvable"));

        // 🔒 Vérification des droits : L'utilisateur a-t-il accès à l'espace du dossier ?
        if (!canAccessDocumentSpace(folder.getDocumentSpace(), currentUser)) {
            throw new RuntimeException("Accès refusé à cet espace documentaire.");
        }

        Document doc = Document.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .originalFileName(file.getOriginalFilename())
                .fileType(file.getContentType())
                .fileSize(file.getSize())
                .storagePath(objectName)
                .status(DocumentStatus.ACTIVE)
                .folder(folder)
                .category(request.getCategoryId() != null ?
                        categoryRepository.findById(request.getCategoryId()).orElse(null) : null)
                .createdBy(currentUser)
                .build();

        Document savedDoc = documentRepository.save(doc);
        return mapToResponse(savedDoc, currentUser);
    }

    @Override
    public List<DocumentResponse> getDocumentsByFolder(UUID folderId, User currentUser) {
        var folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Dossier introuvable"));
        if (!canAccessDocumentSpace(folder.getDocumentSpace(), currentUser)) {
            throw new RuntimeException("Accès refusé.");
        }
        // ✅ Filtrer UNIQUEMENT les documents ACTIFS (pour que les documents mis en corbeille ne s'affichent pas)
        return documentRepository.findAllByFolderIdAndStatus(folderId, DocumentStatus.ACTIVE).stream()
                .map(doc -> mapToResponse(doc, currentUser))
                .collect(Collectors.toList());
    }

    @Override
    public DocumentResponse getDocumentById(UUID id, User currentUser) {
        var doc = documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document introuvable"));
        if (!canReadDocument(doc, currentUser)) {
            throw new RuntimeException("Accès refusé.");
        }
        return mapToResponse(doc, currentUser);
    }

    @Override
    public void downloadDocument(UUID id, HttpServletResponse response, User currentUser) {
        var doc = documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document introuvable"));
        if (!canReadDocument(doc, currentUser)) {
            throw new RuntimeException("Accès refusé.");
        }

        try (InputStream is = storageService.downloadFile(doc.getStoragePath())) {
            response.setContentType(doc.getFileType());
            response.setHeader("Content-Disposition", "attachment; filename=\"" + doc.getOriginalFileName() + "\"");
            response.setContentLengthLong(doc.getFileSize());
            is.transferTo(response.getOutputStream());
            response.flushBuffer();
        } catch (Exception e) {
            log.error("Erreur lors de l'écriture du fichier dans la réponse : {}", e.getMessage());
        }
    }

    @Override
    public void deleteDocument(UUID id, User currentUser) {
        var doc = documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document introuvable"));
        if (!canAccessDocumentSpace(doc.getFolder().getDocumentSpace(), currentUser)) {
            throw new RuntimeException("Accès refusé.");
        }
        doc.setStatus(DocumentStatus.DELETED);
        documentRepository.save(doc);
    }

    @Override
    public void restoreDocument(UUID id, User currentUser) {
        var doc = documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document introuvable"));
        if (!canAccessDocumentSpace(doc.getFolder().getDocumentSpace(), currentUser)) {
            throw new RuntimeException("Accès refusé.");
        }
        doc.setStatus(DocumentStatus.ACTIVE);
        documentRepository.save(doc);
    }

    @Override
    public List<DocumentResponse> getTrashedDocuments(User currentUser) {
        var personalSpace = documentSpaceService.getOrCreatePersonalSpace(currentUser.getId());
        return documentRepository.findAllByStatus(DocumentStatus.DELETED).stream()
                .filter(doc -> doc.getFolder() != null
                        && doc.getFolder().getDocumentSpace() != null
                        && doc.getFolder().getDocumentSpace().getId().equals(personalSpace.getId()))
                .map(doc -> mapToResponse(doc, currentUser))
                .collect(Collectors.toList());
    }

    @Override
    public List<DocumentResponse> getSharedDocuments(User currentUser) {
        List<DocumentShare> shares = documentShareRepository.findAllBySharedWithId(currentUser.getId());
        return shares.stream()
                .map(DocumentShare::getDocument)
                .filter(doc -> doc != null && doc.getStatus() == DocumentStatus.ACTIVE)
                .filter(doc -> canReadDocument(doc, currentUser))
                .distinct()
                .map(doc -> mapToResponse(doc, currentUser))
                .collect(Collectors.toList());
    }

    @Override
    public List<DocumentResponse> getFavoriteDocuments(User currentUser) {
        List<Favorite> favorites = favoriteRepository.findAllByUserId(currentUser.getId());
        return favorites.stream()
                .map(Favorite::getDocument)
                .filter(doc -> doc != null && doc.getStatus() == DocumentStatus.ACTIVE)
                .filter(doc -> canReadDocument(doc, currentUser))
                .distinct()
                .map(doc -> mapToResponse(doc, currentUser))
                .collect(Collectors.toList());
    }

    // ✅ Tâche 3 : Toggle Favori
    @Override
    public boolean toggleFavorite(UUID documentId, User currentUser) {
        var doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document introuvable"));

        if (!canReadDocument(doc, currentUser)) {
            throw new RuntimeException("Accès refusé.");
        }

        var existingFav = favoriteRepository.findByUserIdAndDocumentId(currentUser.getId(), documentId);
        if (existingFav.isPresent()) {
            favoriteRepository.delete(existingFav.get());
            return false;
        } else {
            Favorite favorite = Favorite.builder()
                    .user(currentUser)
                    .document(doc)
                    .build();
            favoriteRepository.save(favorite);
            return true;
        }
    }

    // ✅ Tâche 4 : Partager un document
    @Override
    public void shareDocument(UUID documentId, List<UUID> userIds, User currentUser) {
        var doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document introuvable"));

        if (!canAccessDocumentSpace(doc.getFolder().getDocumentSpace(), currentUser)) {
            throw new RuntimeException("Accès refusé pour partager ce document.");
        }

        List<DocumentShare> currentShares = documentShareRepository.findAllByDocumentId(documentId);
        Set<UUID> targetUserIds = userIds != null ? new HashSet<>(userIds) : new HashSet<>();

        // Supprimer les partages retirés
        for (DocumentShare share : currentShares) {
            if (!targetUserIds.contains(share.getSharedWith().getId())) {
                documentShareRepository.delete(share);
            }
        }

        // Ajouter les nouveaux partages
        Set<UUID> alreadySharedUserIds = currentShares.stream()
                .map(s -> s.getSharedWith().getId())
                .collect(Collectors.toSet());

        for (UUID targetId : targetUserIds) {
            if (!alreadySharedUserIds.contains(targetId) && !targetId.equals(currentUser.getId())) {
                var targetUser = userRepository.findById(targetId)
                        .orElseThrow(() -> new RuntimeException("Utilisateur introuvable : " + targetId));
                DocumentShare share = DocumentShare.builder()
                        .document(doc)
                        .sharedWith(targetUser)
                        .permission(DocumentPermission.VIEW)
                        .build();
                documentShareRepository.save(share);
            }
        }
    }

    @Override
    public List<UUID> getSharedUserIds(UUID documentId, User currentUser) {
        var doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document introuvable"));

        if (!canReadDocument(doc, currentUser)) {
            throw new RuntimeException("Accès refusé.");
        }

        return documentShareRepository.findAllByDocumentId(documentId).stream()
                .map(share -> share.getSharedWith().getId())
                .collect(Collectors.toList());
    }

    // ✅ Tâche 5 : Suppression définitive
    @Override
    public void deleteDocumentPermanently(UUID documentId, User currentUser) {
        var doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document introuvable"));

        if (!canAccessDocumentSpace(doc.getFolder().getDocumentSpace(), currentUser)) {
            throw new RuntimeException("Accès refusé pour supprimer définitivement ce document.");
        }

        // 1. Supprimer le fichier physique dans MinIO
        try {
            storageService.deleteFile(doc.getStoragePath());
        } catch (Exception e) {
            log.warn("Impossible de supprimer le fichier MinIO {} : {}", doc.getStoragePath(), e.getMessage());
        }

        // 2. Supprimer les favoris et partages liés
        favoriteRepository.deleteAllByDocumentId(documentId);
        documentShareRepository.deleteAllByDocumentId(documentId);

        // 3. Supprimer le document de la base
        documentRepository.delete(doc);
    }

    // 🔒 Logique de vérification des droits
    private boolean canAccessDocumentSpace(DocumentSpace space, User user) {
        if (space == null) return false;
        if (user.getRole().getName().name().equals("ADMIN")) return true;
        if (space.getUser() != null && space.getUser().getId().equals(user.getId())) return true;
        if (space.getTeam() != null && user.getTeam() != null && space.getTeam().getId().equals(user.getTeam().getId())) return true;
        return false;
    }

    private boolean canReadDocument(Document doc, User user) {
        if (canAccessDocumentSpace(doc.getFolder().getDocumentSpace(), user)) return true;
        return documentShareRepository.existsByDocumentIdAndSharedWithId(doc.getId(), user.getId());
    }

    private DocumentResponse mapToResponse(Document doc, User currentUser) {
        DocumentResponse resp = new DocumentResponse();
        resp.setId(doc.getId());
        resp.setTitle(doc.getTitle());
        resp.setDescription(doc.getDescription());
        resp.setOriginalFileName(doc.getOriginalFileName());
        resp.setFileType(doc.getFileType());
        resp.setFileSize(doc.getFileSize());
        resp.setStatus(doc.getStatus());
        resp.setFolderId(doc.getFolder() != null ? doc.getFolder().getId() : null);
        resp.setCategoryId(doc.getCategory() != null ? doc.getCategory().getId() : null);
        resp.setCategoryName(doc.getCategory() != null ? doc.getCategory().getName() : null);
        resp.setCreatedById(doc.getCreatedBy() != null ? doc.getCreatedBy().getId() : null);
        resp.setCreatedByName(doc.getCreatedBy() != null ?
                doc.getCreatedBy().getFirstName() + " " + doc.getCreatedBy().getLastName() : "Inconnu");
        resp.setCreatedAt(doc.getCreatedAt());
        resp.setUpdatedAt(doc.getUpdatedAt());

        if (currentUser != null && doc.getId() != null) {
            resp.setFavorite(favoriteRepository.existsByUserIdAndDocumentId(currentUser.getId(), doc.getId()));
        }

        return resp;
    }
}
