package com.archivist.project;

import java.time.Instant;
import java.util.UUID;

public record ProjectResponse(
    UUID id,
    String name,
    String description,
    Visibility visibility,
    Instant createdAt,
    Instant updatedAt) {

    public static ProjectResponse from(Project p) {
        return new ProjectResponse(p.getId(), p.getName(), p.getDescription(), p.getVisibility(), p.getCreatedAt(), p.getUpdatedAt());
    }
}