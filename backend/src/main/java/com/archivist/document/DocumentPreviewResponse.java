package com.archivist.document;

import com.archivist.document.type.FieldKind;
import com.archivist.document.type.SystemKey;
import java.util.List;
import java.util.UUID;

public record DocumentPreviewResponse(
        UUID id,
        String title,
        TypeInfo type,
        List<PreviewField> fields) {

    public record TypeInfo(UUID id, String name, SystemKey systemKey) {
    }

    public record PreviewField(String key, String label, FieldKind kind, Object value) {
    }
}