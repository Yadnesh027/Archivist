
package com.archivist.document;

import com.archivist.document.type.DocumentType;
import com.archivist.project.Project;
import com.archivist.user.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false, updatable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "type_id", nullable = false, updatable = false)
    private DocumentType documentType;

    @Column(nullable = false, length = 200)
    private String title;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> metadata = new HashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> content;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Document() {}

    public Document(Project project, DocumentType documentType, String title,
                    Map<String, Object> metadata, Map<String, Object> content,
                    User createdBy) {
        this.project = project;
        this.documentType = documentType;
        this.title = title;
        this.metadata = metadata == null
                ? new HashMap<>()
                : new HashMap<>(metadata);
        this.content = content == null
                ? null
                : new HashMap<>(content);
        this.createdBy = createdBy;
    }

    public void update(String title, Map<String, Object> metadata,
                       Map<String, Object> content) {
        this.title = title;
        this.metadata = metadata == null
                ? new HashMap<>()
                : new HashMap<>(metadata);
        this.content = content == null
                ? null
                : new HashMap<>(content);
    }

    public UUID getId() { return id; }
    public Long getVersion() { return version; }
    public Project getProject() { return project; }
    public DocumentType getDocumentType() { return documentType; }
    public String getTitle() { return title; }
    public Map<String, Object> getMetadata() { return metadata; }
    public Map<String, Object> getContent() { return content; }
    public User getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
