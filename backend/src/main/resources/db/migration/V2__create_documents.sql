CREATE TABLE document_types (
    id          UUID PRIMARY KEY,
    project_id  UUID         NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    system_key  VARCHAR(20)
                CHECK (system_key IN ('CHARACTER', 'LOCATION', 'CHAPTER', 'ITEM', 'NOTE')),
    name        VARCHAR(60)  NOT NULL,
    has_content BOOLEAN      NOT NULL DEFAULT FALSE,
    sort_order  INTEGER      NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    UNIQUE (project_id, id),
    UNIQUE (project_id, system_key)
);

CREATE UNIQUE INDEX uq_document_types_name ON document_types (project_id, LOWER(name));

CREATE TABLE document_type_fields (
    id         UUID PRIMARY KEY,
    type_id    UUID         NOT NULL REFERENCES document_types (id) ON DELETE CASCADE,
    field_key  VARCHAR(50)  NOT NULL CHECK (field_key ~ '^[a-z][a-z0-9_]*$'),
    label      VARCHAR(100) NOT NULL,
    kind       VARCHAR(20)  NOT NULL
               CHECK (kind IN ('TEXT', 'LONG_TEXT', 'NUMBER', 'SELECT', 'TAGS')),
    required   BOOLEAN      NOT NULL DEFAULT FALSE,
    options    JSONB        CHECK (options IS NULL OR jsonb_typeof(options) = 'array'),
    sort_order INTEGER      NOT NULL DEFAULT 0,
    UNIQUE (type_id, field_key),
    CHECK (kind <> 'SELECT' OR options IS NOT NULL)
);

CREATE TABLE documents (
    id         UUID PRIMARY KEY,
    project_id UUID         NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    type_id    UUID         NOT NULL,
    title      VARCHAR(200) NOT NULL,
    metadata   JSONB        NOT NULL DEFAULT '{}'::jsonb
               CHECK (jsonb_typeof(metadata) = 'object'),
    content    JSONB,
    created_by UUID         REFERENCES users (id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,
    FOREIGN KEY (project_id, type_id)
        REFERENCES document_types (project_id, id) ON DELETE CASCADE
);

CREATE INDEX idx_documents_project_type ON documents (project_id, type_id);