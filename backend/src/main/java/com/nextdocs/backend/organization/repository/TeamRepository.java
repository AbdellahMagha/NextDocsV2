package com.nextdocs.backend.organization.repository;

import com.nextdocs.backend.organization.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamRepository extends JpaRepository<Team, UUID> {

    @Query("SELECT t FROM Team t LEFT JOIN FETCH t.members LEFT JOIN FETCH t.manager WHERE t.id = :id")
    Optional<Team> findByIdWithMembersAndManager(UUID id);

    // ✅ CORRIGÉ : Une seule méthode findByManagerId, qui retourne une List<Team>
    // (car un manager peut gérer plusieurs équipes)
    List<Team> findByManagerId(UUID managerId);
}