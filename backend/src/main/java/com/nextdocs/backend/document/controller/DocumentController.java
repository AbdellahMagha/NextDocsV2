package com.nextdocs.backend.document.controller;

import com.nextdocs.backend.document.dto.DocumentResponse;
import com.nextdocs.backend.document.dto.DocumentShareRequest;
import com.nextdocs.backend.document.dto.DocumentUploadRequest;
import com.nextdocs.backend.document.service.DocumentService;
import com.nextdocs.backend.user.entity.User;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final UserDetailsService userDetailsService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse uploadDocument(
            @RequestPart("file") MultipartFile file,
            @RequestPart("metadata") @Valid DocumentUploadRequest request,
            Authentication authentication
    ) {
        User user = getUserFromAuthentication(authentication);
        return documentService.uploadDocument(request, file, user);
    }

    @GetMapping("/folder/{folderId}")
    public List<DocumentResponse> getDocumentsByFolder(@PathVariable UUID folderId, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return documentService.getDocumentsByFolder(folderId, user);
    }

    @GetMapping("/trash")
    public List<DocumentResponse> getTrashedDocuments(Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return documentService.getTrashedDocuments(user);
    }

    @GetMapping("/shared")
    public List<DocumentResponse> getSharedDocuments(Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return documentService.getSharedDocuments(user);
    }

    @GetMapping("/favorites")
    public List<DocumentResponse> getFavoriteDocuments(Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return documentService.getFavoriteDocuments(user);
    }

    @GetMapping("/{id}")
    public DocumentResponse getDocumentById(@PathVariable UUID id, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return documentService.getDocumentById(id, user);
    }

    @GetMapping("/{id}/download")
    public void downloadDocument(@PathVariable UUID id, HttpServletResponse response, Authentication authentication) throws IOException {
        User user = getUserFromAuthentication(authentication);
        documentService.downloadDocument(id, response, user);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDocument(@PathVariable UUID id, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        documentService.deleteDocument(id, user);
    }

    @PatchMapping("/{id}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restoreDocument(@PathVariable UUID id, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        documentService.restoreDocument(id, user);
    }

    // ✅ Tâche 3 : Toggle Favori
    @PostMapping("/{id}/favorite")
    public boolean toggleFavorite(@PathVariable UUID id, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return documentService.toggleFavorite(id, user);
    }

    // ✅ Tâche 4 : Partager un document
    @PostMapping("/{id}/share")
    @ResponseStatus(HttpStatus.OK)
    public void shareDocument(
            @PathVariable UUID id,
            @RequestBody @Valid DocumentShareRequest request,
            Authentication authentication
    ) {
        User user = getUserFromAuthentication(authentication);
        documentService.shareDocument(id, request.getUserIds(), user);
    }

    // ✅ Tâche 4 : Obtenir les utilisateurs avec qui le document est partagé
    @GetMapping("/{id}/shares")
    public List<UUID> getSharedUserIds(@PathVariable UUID id, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return documentService.getSharedUserIds(id, user);
    }

    // ✅ Tâche 5 : Suppression définitive dans la corbeille
    @DeleteMapping("/{id}/permanent")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDocumentPermanently(@PathVariable UUID id, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        documentService.deleteDocumentPermanently(id, user);
    }

    private User getUserFromAuthentication(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new RuntimeException("Non authentifié");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof User) {
            return (User) principal;
        }
        String email = authentication.getName();
        return (User) userDetailsService.loadUserByUsername(email);
    }
}