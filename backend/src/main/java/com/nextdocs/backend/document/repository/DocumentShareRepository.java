package com.nextdocs.backend.document.repository;

import com.nextdocs.backend.document.entity.DocumentShare;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentShareRepository extends JpaRepository<DocumentShare, UUID> {
    @EntityGraph(attributePaths = {"document", "sharedWith"})
    List<DocumentShare> findAllByDocumentId(UUID documentId);

    @EntityGraph(attributePaths = {"document", "document.folder", "document.createdBy", "document.category", "sharedWith"})
    List<DocumentShare> findAllBySharedWithId(UUID sharedWithId);

    boolean existsByDocumentIdAndSharedWithId(UUID documentId, UUID sharedWithId);

    void deleteAllByDocumentId(UUID documentId);
}
