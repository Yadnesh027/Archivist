package com.archivist.document;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record DocumentResponse(
        UUID id,
        UUID projectId,
        UUID typeId,
        String title,
        Map<String, Object> metadata,
        Map<String, Object> content,
        Long version,
        Instant createdAt,
        Instant updatedAt) {

    public static DocumentResponse from(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getProject().getId(),
                document.getDocumentType().getId(),
                document.getTitle(),
                document.getMetadata(),
                document.getContent(),
                document.getVersion(),
                document.getCreatedAt(),
                document.getUpdatedAt());
    }
}