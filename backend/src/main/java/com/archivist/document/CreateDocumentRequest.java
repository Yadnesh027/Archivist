
package com.archivist.document;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record CreateDocumentRequest(

        @NotBlank
        @Size(max = 200)
        String title,

        Map<String, Object> metadata,

        Map<String, Object> content
) {}
