package com.nextdocs.backend.document.dto;

import com.nextdocs.backend.document.entity.Folder;

import java.util.UUID;

/**
 * DTO de réponse pour éviter la sérialisation directe des entités JPA (relations LAZY),
 * ce qui provoque des LazyInitializationException quand spring.jpa.open-in-view=false.
 */
public record FolderResponse(
        UUID id,
        String name,
        String description,
        UUID parentFolderId,
        UUID documentSpaceId
) {
    public static FolderResponse fromEntity(Folder folder) {
        if (folder == null) return null;

        UUID parentId = folder.getParentFolder() != null ? folder.getParentFolder().getId() : null;
        UUID spaceId = folder.getDocumentSpace() != null ? folder.getDocumentSpace().getId() : null;

        return new FolderResponse(
                folder.getId(),
                folder.getName(),
                folder.getDescription(),
                parentId,
                spaceId
        );
    }
}

