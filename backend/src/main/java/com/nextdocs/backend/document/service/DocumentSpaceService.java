package com.nextdocs.backend.document.service;

import com.nextdocs.backend.document.entity.DocumentSpace;
import java.util.UUID;

public interface DocumentSpaceService {
    DocumentSpace getOrCreatePersonalSpace(UUID userId);
    DocumentSpace getOrCreateTeamSpace(UUID teamId);
}