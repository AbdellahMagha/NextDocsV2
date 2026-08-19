package com.nextdocs.backend.user.repository;

import com.nextdocs.backend.auth.entity.RoleName;
import com.nextdocs.backend.user.entity.User;
import com.nextdocs.backend.user.entity.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, UUID id);

    List<User> findAllByStatus(UserStatus status);

    Page<User> findAllByStatus(
            UserStatus status,
            Pageable pageable
    );

    // ✅ NOUVEAU : Trouver tous les utilisateurs ayant un ID d'équipe spécifique
    List<User> findAllByTeamId(UUID teamId);
}