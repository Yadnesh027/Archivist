package com.archivist.document;

import com.archivist.common.ValidationFailedException;
import com.archivist.document.type.DocumentTypeField;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class DocumentMetadataValidator {

    private static final int MAX_TEXT = 500;
    private static final int MAX_LONG_TEXT = 20_000;
    private static final int MAX_TAGS = 50;
    private static final int MAX_TAG_LENGTH = 50;

    public Map<String, Object> validate(
            List<DocumentTypeField> fields,
            Map<String, Object> metadata) {

        Map<String, Object> values = metadata == null ? Map.of() : metadata;

        Set<String> allowedKeys = new HashSet<>();
        for (DocumentTypeField field : fields) {
            allowedKeys.add(field.getFieldKey());
        }
        for (String key : values.keySet()) {
            if (!allowedKeys.contains(key)) {
                throw new ValidationFailedException("Unknown metadata field: " + key);
            }
        }

        Map<String, Object> cleaned = new LinkedHashMap<>();
        for (DocumentTypeField field : fields) {
            String key = field.getFieldKey();
            Object value = values.get(key);

            if (isMissing(value)) {
                if (field.isRequired()) {
                    throw new ValidationFailedException(
                            "Required field '" + key + "' is missing");
                }
                continue;
            }
            cleaned.put(key, cleanValue(field, value));
        }
        return cleaned;
    }

    private boolean isMissing(Object value) {
        return value == null
                || (value instanceof String text && text.isBlank())
                || (value instanceof List<?> list && list.isEmpty());
    }

    private Object cleanValue(DocumentTypeField field, Object value) {
        String key = field.getFieldKey();
        return switch (field.getKind()) {
            case TEXT -> cleanText(key, value, MAX_TEXT);
            case LONG_TEXT -> cleanText(key, value, MAX_LONG_TEXT);
            case NUMBER -> cleanNumber(key, value);
            case SELECT -> cleanSelect(field, value);
            case TAGS -> cleanTags(key, value);
        };
    }

    private String cleanText(String key, Object value, int maxLength) {
        if (!(value instanceof String text)) {
            throw invalidType(key, "a string");
        }
        String trimmed = text.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationFailedException(
                    "Field '" + key + "' must be at most " + maxLength + " characters");
        }
        return trimmed;
    }

    private Number cleanNumber(String key, Object value) {
        if (value instanceof Number number && Double.isFinite(number.doubleValue())) {
            return number;
        }
        throw invalidType(key, "a number");
    }

    private String cleanSelect(DocumentTypeField field, Object value) {
        String key = field.getFieldKey();
        String selected = cleanText(key, value, MAX_TEXT);
        if (field.getOptions() == null || !field.getOptions().contains(selected)) {
            throw new ValidationFailedException("Invalid option for field '" + key + "'");
        }
        return selected;
    }

    private List<String> cleanTags(String key, Object value) {
        if (!(value instanceof List<?> items)) {
            throw invalidType(key, "an array of strings");
        }
        if (items.size() > MAX_TAGS) {
            throw new ValidationFailedException(
                    "Field '" + key + "' may have at most " + MAX_TAGS + " items");
        }
        List<String> tags = new ArrayList<>();
        for (Object item : items) {
            String tag = item instanceof String text ? text.trim() : null;
            if (tag == null || tag.isEmpty() || tag.length() > MAX_TAG_LENGTH) {
                throw new ValidationFailedException(
                        "Items of field '" + key + "' must be non-empty strings of at most "
                                + MAX_TAG_LENGTH + " characters");
            }
            tags.add(tag);
        }
        return tags;
    }

    private ValidationFailedException invalidType(String key, String expected) {
        return new ValidationFailedException("Field '" + key + "' must be " + expected);
    }
}