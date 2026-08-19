package com.nextdocs.backend.document.repository;

import com.nextdocs.backend.document.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
}