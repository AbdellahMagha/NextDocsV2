package com.nextdocs.backend.document.service;

import com.nextdocs.backend.document.entity.DocumentSpace;
import com.nextdocs.backend.document.repository.DocumentSpaceRepository;
import com.nextdocs.backend.organization.repository.TeamRepository;
import com.nextdocs.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class DocumentSpaceServiceImpl implements DocumentSpaceService {

    private final DocumentSpaceRepository documentSpaceRepository;
    private final UserRepository userRepository;
    private final TeamRepository teamRepository;

    @Override
    public DocumentSpace getOrCreatePersonalSpace(UUID userId) {
        return documentSpaceRepository.findByUserId(userId)
                .orElseGet(() -> {
                    DocumentSpace newSpace = DocumentSpace.builder()
                            .user(userRepository.findById(userId)
                                    .orElseThrow(() -> new RuntimeException("Utilisateur introuvable")))
                            .build();
                    return documentSpaceRepository.save(newSpace);
                });
    }

    @Override
    public DocumentSpace getOrCreateTeamSpace(UUID teamId) {
        return documentSpaceRepository.findByTeamId(teamId)
                .orElseGet(() -> {
                    DocumentSpace newSpace = DocumentSpace.builder()
                            .team(teamRepository.findById(teamId)
                                    .orElseThrow(() -> new RuntimeException("Équipe introuvable")))
                            .build();
                    return documentSpaceRepository.save(newSpace);
                });
    }
}