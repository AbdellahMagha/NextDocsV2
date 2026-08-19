package com.nextdocs.backend.document.dto;

import com.nextdocs.backend.document.entity.DocumentPermission;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentShareRequest {

    @NotNull(message = "La liste des utilisateurs ne peut pas être nulle")
    private List<UUID> userIds;

    private DocumentPermission permission = DocumentPermission.VIEW;
}
