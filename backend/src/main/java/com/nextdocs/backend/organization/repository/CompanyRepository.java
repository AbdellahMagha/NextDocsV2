package com.nextdocs.backend.organization.repository;

import com.nextdocs.backend.organization.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface CompanyRepository extends JpaRepository<Company, UUID> {
}