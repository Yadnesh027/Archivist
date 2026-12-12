package com.archivist.document;

import jakarta.validation.constraints.Size;
import java.util.Map;

public record UpdateDocumentRequest(
        @Size(max = 200) String title,
        Map<String, Object> metadata,
        Map<String, Object> content,
        Long version) {

    public UpdateDocumentRequest(String title, Map<String, Object> metadata,
                                 Map<String, Object> content) {
        this(title, metadata, content, null);
    }
}