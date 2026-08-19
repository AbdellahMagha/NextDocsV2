package com.nextdocs.backend.document.dto;

import com.nextdocs.backend.document.entity.DocumentStatus;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class DocumentResponse {
    private UUID id;
    private String title;
    private String description;
    private String originalFileName;
    private String fileType;
    private Long fileSize;
    private DocumentStatus status;
    private UUID folderId;
    private UUID categoryId;
    private String categoryName;
    private UUID createdById;
    private String createdByName; // Prénom + Nom
    private boolean favorite;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}