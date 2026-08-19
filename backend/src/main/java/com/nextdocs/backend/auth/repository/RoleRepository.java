package com.nextdocs.backend.auth.repository;

import com.nextdocs.backend.auth.entity.Role;
import com.nextdocs.backend.auth.entity.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByName(RoleName name);

}