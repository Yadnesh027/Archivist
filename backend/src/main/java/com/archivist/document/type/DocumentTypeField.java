package com.archivist.document.type;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "document_type_fields")
public class DocumentTypeField {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "type_id", nullable = false, updatable = false)
    private DocumentType type;

    @Column(name = "field_key", nullable = false, updatable = false)
    private String fieldKey;

    @Column(nullable = false)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FieldKind kind;

    @Column(nullable = false)
    private boolean required;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> options;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected DocumentTypeField() {}

    public DocumentTypeField(DocumentType type, String fieldKey, String label, FieldKind kind,
                             boolean required, List<String> options, int sortOrder) {
        this.type = type;
        this.fieldKey = fieldKey;
        this.label = label;
        this.kind = kind;
        this.required = required;
        this.options = options == null ? null : new ArrayList<>(options);
        this.sortOrder = sortOrder;
    }

    public UUID getId() { return id; }
    public DocumentType getType() { return type; }
    public String getFieldKey() { return fieldKey; }
    public String getLabel() { return label; }
    public FieldKind getKind() { return kind; }
    public boolean isRequired() { return required; }
    public List<String> getOptions() { return options; }
    public int getSortOrder() { return sortOrder; }
}