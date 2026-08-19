package com.nextdocs.backend.document.repository;

import com.nextdocs.backend.document.entity.Document;
import com.nextdocs.backend.document.entity.DocumentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    @EntityGraph(attributePaths = {"folder", "folder.documentSpace", "folder.documentSpace.user", "folder.documentSpace.team", "category", "createdBy"})
    Optional<Document> findById(UUID id);

    @EntityGraph(attributePaths = {"folder", "folder.documentSpace", "folder.documentSpace.user", "folder.documentSpace.team", "category", "createdBy"})
    List<Document> findAllByFolderId(UUID folderId);

    @EntityGraph(attributePaths = {"folder", "folder.documentSpace", "folder.documentSpace.user", "folder.documentSpace.team", "category", "createdBy"})
    List<Document> findAllByFolderIdAndStatus(UUID folderId, DocumentStatus status);

    @EntityGraph(attributePaths = {"folder", "folder.documentSpace", "folder.documentSpace.user", "folder.documentSpace.team", "category", "createdBy"})
    List<Document> findAllByStatus(DocumentStatus status);
}