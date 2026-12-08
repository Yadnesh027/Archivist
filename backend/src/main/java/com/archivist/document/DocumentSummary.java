package com.archivist.document;

import java.time.Instant;
import java.util.UUID;

public record DocumentSummary(UUID id, UUID typeId, String title, Instant updatedAt) {
}