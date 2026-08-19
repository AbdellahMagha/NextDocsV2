package com.nextdocs.backend.document.entity;

import com.nextdocs.backend.common.entity.BaseEntity;
import com.nextdocs.backend.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "documents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Document extends BaseEntity {

    @Column(nullable = false, length = 255)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, length = 255)
    private String originalFileName;

    @Column(nullable = false, length = 255)
    private String fileType; // MIME type

    @Column(nullable = false)
    private Long fileSize; // en octets

    @Column(nullable = false, length = 500)
    private String storagePath; // clé dans MinIO (ou chemin relatif)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentStatus status; // ACTIVE, DELETED

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "folder_id", nullable = false)
    private Folder folder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy; // créateur du document
}