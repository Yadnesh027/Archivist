package com.archivist.reference;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "document_references")
public class DocumentReference {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(name = "source_document_id", nullable = false, updatable = false)
    private UUID sourceDocumentId;

    @Column(name = "target_document_id", nullable = false, updatable = false)
    private UUID targetDocumentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private ReferenceKind kind;

    @Column(name = "mention_count", nullable = false)
    private int mentionCount;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DocumentReference() {
    }

    public DocumentReference(UUID projectId, UUID sourceDocumentId, UUID targetDocumentId,
                             ReferenceKind kind, int mentionCount) {
        this.projectId = projectId;
        this.sourceDocumentId = sourceDocumentId;
        this.targetDocumentId = targetDocumentId;
        this.kind = kind;
        this.mentionCount = mentionCount;
    }

    public void changeMentionCount(int mentionCount) {
        this.mentionCount = mentionCount;
    }

    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public UUID getSourceDocumentId() { return sourceDocumentId; }
    public UUID getTargetDocumentId() { return targetDocumentId; }
    public ReferenceKind getKind() { return kind; }
    public int getMentionCount() { return mentionCount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}