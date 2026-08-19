package com.nextdocs.backend.document.entity;

import com.nextdocs.backend.common.entity.BaseEntity;
import com.nextdocs.backend.user.entity.User;
import com.nextdocs.backend.organization.entity.Team;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "document_spaces")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentSpace extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    // Validation métier : un espace appartient soit à un utilisateur, soit à une équipe (jamais les deux)
    @PrePersist
    @PreUpdate
    private void validate() {
        if ((user == null && team == null) || (user != null && team != null)) {
            throw new IllegalStateException("DocumentSpace must have exactly one owner: either a User or a Team");
        }
    }
}