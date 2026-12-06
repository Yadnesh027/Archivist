package com.archivist.document.type;

import com.archivist.project.Project;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "document_types")
public class DocumentType {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false, updatable = false)
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(name = "system_key", updatable = false)
    private SystemKey systemKey;

    @Column(nullable = false)
    private String name;

    @Column(name = "has_content", nullable = false)
    private boolean hasContent;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DocumentType() {}

    public DocumentType(Project project, SystemKey systemKey, String name,
                        boolean hasContent, int sortOrder) {
        this.project = project;
        this.systemKey = systemKey;
        this.name = name;
        this.hasContent = hasContent;
        this.sortOrder = sortOrder;
    }

    public UUID getId() { return id; }
    public Project getProject() { return project; }
    public SystemKey getSystemKey() { return systemKey; }
    public String getName() { return name; }
    public boolean hasContent() { return hasContent; }
    public int getSortOrder() { return sortOrder; }
}