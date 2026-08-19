package com.nextdocs.backend.document.repository;

import com.nextdocs.backend.document.entity.Folder;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FolderRepository extends JpaRepository<Folder, UUID> {
    @EntityGraph(attributePaths = {"documentSpace", "documentSpace.user", "documentSpace.team"})
    Optional<Folder> findById(UUID id);

    @EntityGraph(attributePaths = {"documentSpace", "documentSpace.user", "documentSpace.team"})
    List<Folder> findAllByDocumentSpaceId(UUID documentSpaceId);

    @EntityGraph(attributePaths = {"documentSpace", "documentSpace.user", "documentSpace.team"})
    List<Folder> findAllByParentFolderId(UUID parentFolderId);

    @EntityGraph(attributePaths = {"documentSpace", "documentSpace.user", "documentSpace.team"})
    List<Folder> findAllByDocumentSpaceIdAndParentFolderIsNullOrderByNameAsc(UUID documentSpaceId);

    @EntityGraph(attributePaths = {"documentSpace", "documentSpace.user", "documentSpace.team"})
    List<Folder> findAllByParentFolderIdOrderByNameAsc(UUID parentFolderId);
}
