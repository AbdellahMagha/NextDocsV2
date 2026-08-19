package com.nextdocs.backend.document.repository;

import com.nextdocs.backend.document.entity.Favorite;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FavoriteRepository extends JpaRepository<Favorite, UUID> {
    @EntityGraph(attributePaths = {"document", "document.folder", "document.createdBy", "document.category"})
    List<Favorite> findAllByUserId(UUID userId);

    boolean existsByUserIdAndDocumentId(UUID userId, UUID documentId);

    Optional<Favorite> findByUserIdAndDocumentId(UUID userId, UUID documentId);

    void deleteByUserIdAndDocumentId(UUID userId, UUID documentId);

    void deleteAllByDocumentId(UUID documentId);
}