package com.nextdocs.backend.document.repository;

import com.nextdocs.backend.document.entity.DocumentSpace;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentSpaceRepository extends JpaRepository<DocumentSpace, UUID> {
    @EntityGraph(attributePaths = {"user", "team"})
    Optional<DocumentSpace> findById(UUID id);

    @EntityGraph(attributePaths = {"user", "team"})
    List<DocumentSpace> findAll();

    @EntityGraph(attributePaths = {"user", "team"})
    Optional<DocumentSpace> findByUserId(UUID userId);

    @EntityGraph(attributePaths = {"user", "team"})
    Optional<DocumentSpace> findByTeamId(UUID teamId);
}