package com.nextdocs.backend.document.controller;

import com.nextdocs.backend.document.dto.FolderCreateRequest;
import com.nextdocs.backend.document.dto.FolderResponse;
import com.nextdocs.backend.document.dto.FolderUpdateRequest;
import com.nextdocs.backend.document.entity.Folder;
import com.nextdocs.backend.document.service.FolderService;
import com.nextdocs.backend.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/folders")
@RequiredArgsConstructor
public class FolderController {

    private final FolderService folderService;
    private final UserDetailsService userDetailsService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FolderResponse createFolder(@RequestBody @Valid FolderCreateRequest request, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        Folder folder = folderService.createFolder(request, user);
        return FolderResponse.fromEntity(folder);
    }

    @PutMapping("/{id}")
    public FolderResponse updateFolder(@PathVariable UUID id, @RequestBody @Valid FolderUpdateRequest request, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        Folder folder = folderService.updateFolder(id, request, user);
        return FolderResponse.fromEntity(folder);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFolder(@PathVariable UUID id, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        folderService.deleteFolder(id, user);
    }

    @GetMapping("/root")
    public List<FolderResponse> getRootFolders(Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return folderService.getRootFolders(user)
                .stream()
                .map(FolderResponse::fromEntity)
                .toList();
    }

    @GetMapping("/root/team/{teamId}")
    public List<FolderResponse> getRootFoldersByTeam(@PathVariable UUID teamId, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return folderService.getRootFoldersByTeam(teamId, user)
                .stream()
                .map(FolderResponse::fromEntity)
                .toList();
    }

    @GetMapping("/{id}/children")
    public List<FolderResponse> getChildFolders(@PathVariable UUID id, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        return folderService.getChildFolders(id, user)
                .stream()
                .map(FolderResponse::fromEntity)
                .toList();
    }

    @GetMapping("/{id}")
    public FolderResponse getFolderById(@PathVariable UUID id, Authentication authentication) {
        User user = getUserFromAuthentication(authentication);
        Folder folder = folderService.getFolderById(id, user);
        return FolderResponse.fromEntity(folder);
    }

    private User getUserFromAuthentication(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new InsufficientAuthenticationException("Utilisateur non authentifié");
        } else {
            Object principal = authentication.getPrincipal();
            if (principal instanceof User user) {
                return user;
            }
        }

        Object loadedUser = userDetailsService.loadUserByUsername(authentication.getName());
        if (loadedUser instanceof User user) {
            return user;
        }

        throw new InsufficientAuthenticationException("Impossible de charger l'utilisateur authentifié");
    }
}
