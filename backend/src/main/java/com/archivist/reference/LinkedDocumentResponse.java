package com.archivist.reference;

import com.archivist.document.type.SystemKey;
import java.util.UUID;

public record LinkedDocumentResponse(
        UUID documentId,
        String title,
        UUID typeId,
        String typeName,
        SystemKey systemKey,
        int mentionCount) {
}