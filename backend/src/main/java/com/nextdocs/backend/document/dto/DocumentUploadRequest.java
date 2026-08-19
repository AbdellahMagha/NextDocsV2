package com.nextdocs.backend.document.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DocumentUploadRequest {

    @NotBlank(message = "Le titre du document est obligatoire")
    @Size(max = 200, message = "Le titre du document ne peut pas dépasser 200 caractères")
    private String title;

    @Size(max = 1000, message = "La description ne peut pas dépasser 1000 caractères")
    private String description;

    private UUID categoryId;

    @NotNull(message = "Le dossier de destination est obligatoire")
    private UUID folderId;

    public void setTitle(String title) {
        this.title = title == null ? null : title.trim();
    }

    public void setDescription(String description) {
        this.description = StringUtils.hasText(description) ? description.trim() : null;
    }
}
