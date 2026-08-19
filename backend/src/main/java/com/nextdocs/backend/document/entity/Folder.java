package com.nextdocs.backend.document.entity;

import com.nextdocs.backend.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "folders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Folder extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_folder_id")
    private Folder parentFolder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_space_id", nullable = false)
    private DocumentSpace documentSpace;

    // Relation récursive pour l'arborescence (profondeur infinie)
    // La liste des sous-dossiers n'est pas chargée par défaut (LAZY)
    @OneToMany(mappedBy = "parentFolder", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private java.util.List<Folder> children = new java.util.ArrayList<>();
}