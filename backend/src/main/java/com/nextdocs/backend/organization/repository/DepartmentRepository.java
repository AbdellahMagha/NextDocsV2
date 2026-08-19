package com.nextdocs.backend.organization.repository;

import com.nextdocs.backend.organization.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    // Charger uniquement les départements avec leurs équipes (sans les membres ni managers)
    @Query("SELECT d FROM Department d LEFT JOIN FETCH d.teams")
    List<Department> findAllWithTeams();
}