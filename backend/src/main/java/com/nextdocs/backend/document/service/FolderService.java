package com.nextdocs.backend.document.service;

import com.nextdocs.backend.document.dto.FolderCreateRequest;
import com.nextdocs.backend.document.dto.FolderUpdateRequest;
import com.nextdocs.backend.document.entity.Folder;
import com.nextdocs.backend.user.entity.User;

import java.util.List;
import java.util.UUID;

public interface FolderService {
    Folder createFolder(FolderCreateRequest request, User user);
    Folder updateFolder(UUID id, FolderUpdateRequest request, User user);
    void deleteFolder(UUID id, User user);
    List<Folder> getRootFolders(User user);
    List<Folder> getRootFoldersByTeam(UUID teamId, User user);
    List<Folder> getChildFolders(UUID id, User user);
    Folder getFolderById(UUID id, User user);
}
