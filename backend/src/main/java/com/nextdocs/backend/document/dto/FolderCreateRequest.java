package com.nextdocs.backend.document.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.util.UUID;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FolderCreateRequest {

    @JsonAlias({"folderName", "title"})
    @NotBlank(message = "Le nom du dossier est obligatoire")
    @Size(max = 200, message = "Le nom du dossier ne peut pas dépasser 200 caractères")
    private String name;

    @Size(max = 500, message = "La description ne peut pas dépasser 500 caractères")
    private String description;

    @JsonAlias({"parentId"})
    @JsonDeserialize(using = LenientUuidDeserializer.class)
    private UUID parentFolderId;

    @JsonAlias({"spaceId"})
    @JsonDeserialize(using = LenientUuidDeserializer.class)
    private UUID documentSpaceId;

    @JsonAlias({"teamID"})
    @JsonDeserialize(using = LenientUuidDeserializer.class)
    private UUID teamId;

    public void setName(String name) {
        this.name = name == null ? null : name.trim();
    }

    public void setDescription(String description) {
        this.description = StringUtils.hasText(description) ? description.trim() : null;
    }

    /**
     * Désérialiseur "tolérant" pour UUID :
     * - null -> null
     * - "" / "   " -> null (au lieu d'un 400)
     * - sinon -> UUID.fromString(...)
     */
    public static class LenientUuidDeserializer extends JsonDeserializer<UUID> {
        @Override
        public UUID deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            try {
                String value = p.getValueAsString();
                if (!StringUtils.hasText(value)) {
                    return null;
                }
                return UUID.fromString(value.trim());
            } catch (IllegalArgumentException e) {
                throw InvalidFormatException.from(p, "UUID invalide", p.getValueAsString(), UUID.class);
            } catch (Exception e) {
                throw new IllegalArgumentException("UUID invalide");
            }
        }
    }
}
