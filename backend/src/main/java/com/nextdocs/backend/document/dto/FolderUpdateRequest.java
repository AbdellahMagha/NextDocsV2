package com.nextdocs.backend.document.dto;

import lombok.Data;

@Data
public class FolderUpdateRequest {
    private String name;
    private String description;
}