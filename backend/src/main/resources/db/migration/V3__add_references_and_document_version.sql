-- 1. Documents can be looked up as pair of document id and project id
ALTER TABLE documents
    ADD CONSTRAINT uq_documents_id_project UNIQUE (id, project_id);

-- 2. Version number for documents (Save conflict resolution).
ALTER TABLE documents
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

-- 3. The reference index: one row = "source mentions target".
CREATE TABLE document_references (
    id                 UUID PRIMARY KEY,
    project_id         UUID        NOT NULL,
    source_document_id UUID        NOT NULL,
    target_document_id UUID        NOT NULL,
    kind               VARCHAR(30) NOT NULL DEFAULT 'MENTION'
                       CHECK (kind IN ('MENTION')),
    mention_count      INTEGER     NOT NULL DEFAULT 1,
    created_at         TIMESTAMPTZ NOT NULL,
    updated_at         TIMESTAMPTZ NOT NULL,

    CONSTRAINT uq_document_references_pair
        UNIQUE (source_document_id, target_document_id, kind),
    CONSTRAINT ck_document_references_not_self
        CHECK (source_document_id <> target_document_id),
    CONSTRAINT ck_document_references_count
        CHECK (mention_count >= 1),


    -- Both documents must exist in the SAME project.
    CONSTRAINT fk_document_references_source
        FOREIGN KEY (source_document_id, project_id)
        REFERENCES documents (id, project_id) ON DELETE CASCADE,
    CONSTRAINT fk_document_references_target
        FOREIGN KEY (target_document_id, project_id)
        REFERENCES documents (id, project_id) ON DELETE CASCADE
);

-- Who mentions this document?
CREATE INDEX idx_document_references_target
    ON document_references (target_document_id, kind);