package com.nextdocs.backend.document.service;

import com.nextdocs.backend.document.dto.DocumentUploadRequest;
import com.nextdocs.backend.document.dto.DocumentResponse;
import com.nextdocs.backend.user.entity.User;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface DocumentService {
    DocumentResponse uploadDocument(DocumentUploadRequest request, MultipartFile file, User currentUser);
    List<DocumentResponse> getDocumentsByFolder(UUID folderId, User currentUser);
    DocumentResponse getDocumentById(UUID id, User currentUser);
    void downloadDocument(UUID id, HttpServletResponse response, User currentUser);
    void deleteDocument(UUID id, User currentUser);
    void restoreDocument(UUID id, User currentUser);
    List<DocumentResponse> getTrashedDocuments(User currentUser);

    // ✅ V1 : "Partagés avec moi"
    List<DocumentResponse> getSharedDocuments(User currentUser);

    // ✅ V1 : "Favoris"
    List<DocumentResponse> getFavoriteDocuments(User currentUser);

    // ✅ V1 : Actions avancées
    boolean toggleFavorite(UUID id, User currentUser);
    void shareDocument(UUID id, List<UUID> userIds, User currentUser);
    List<UUID> getSharedUserIds(UUID id, User currentUser);
    void deleteDocumentPermanently(UUID id, User currentUser);
}
