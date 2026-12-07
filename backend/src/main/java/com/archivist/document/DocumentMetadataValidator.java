
package com.archivist.document;

import com.archivist.document.type.DocumentTypeField;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import org.springframework.stereotype.Component;

@Component
public class DocumentMetadataValidator {

    public void validate(
            List<DocumentTypeField> fields,
            Map<String, Object> metadata) {

        Map<String, Object> values = metadata == null ? Map.of() : metadata;

        Set<String> allowedKeys = new HashSet<>();

        for (DocumentTypeField field : fields) {
            allowedKeys.add(field.getFieldKey());
        }

        for (String key : values.keySet()) {
            if (!allowedKeys.contains(key)) {
                throw new ValidationFailedException(
                        "Unknown metadata field: " + key);
            }
        }

        for (DocumentTypeField field : fields) {
            String key = field.getFieldKey();
            Object value = values.get(key);

            if (value == null) {
                if (field.isRequired()) {
                    throw new ValidationFailedException(
                            "Required field '" + key + "' is missing");
                }
                continue;
            }

            validateValue(field, value);
        }
    }

    private void validateValue(DocumentTypeField field, Object value) {
        String key = field.getFieldKey();

        switch (field.getKind()) {
            case TEXT, LONG_TEXT -> {
                if (!(value instanceof String)) {
                    throw invalidType(key, "a string");
                }
            }

            case NUMBER -> {
                if (!(value instanceof Number)) {
                    throw invalidType(key, "a number");
                }
            }

            case SELECT -> {
                if (!(value instanceof String selectedValue)) {
                    throw invalidType(key, "a string");
                }

                if (field.getOptions() == null
                        || !field.getOptions().contains(selectedValue)) {
                    throw new ValidationFailedException(
                            "Invalid option for field '" + key + "'");
                }
            }

            case TAGS -> {
                if (!(value instanceof List<?> tags)
                        || !tags.stream().allMatch(String.class::isInstance)) {
                    throw invalidType(key, "an array of strings");
                }
            }
        }
    }

    private ValidationFailedException invalidType(
            String key, String expected) {

        return new ValidationFailedException(
                "Field '" + key + "' must be " + expected);
    }
}
