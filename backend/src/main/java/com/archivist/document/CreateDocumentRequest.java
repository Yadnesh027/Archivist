package com.archivist.document;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.UUID;

public record CreateDocumentRequest(
        @NotNull UUID typeId,
        @NotBlank @Size(max = 200) String title,
        Map<String, Object> metadata,
        Map<String, Object> content) {
}