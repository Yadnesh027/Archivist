CREATE TABLE users (
    id            UUID PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE UNIQUE INDEX uq_users_email ON users (LOWER(email));

CREATE TABLE projects (
    id          UUID PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    description TEXT,
    owner_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    visibility  VARCHAR(20)  NOT NULL CHECK (visibility IN ('PRIVATE', 'PUBLIC')),
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_projects_owner ON projects (owner_id);