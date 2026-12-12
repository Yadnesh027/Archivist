package com.archivist.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.archivist.common.ValidationFailedException;
import com.archivist.document.type.DocumentTypeField;
import com.archivist.document.type.FieldKind;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DocumentMetadataValidatorTest {

    private final DocumentMetadataValidator validator = new DocumentMetadataValidator();

    private final List<DocumentTypeField> fields = List.of(
            field("age", FieldKind.NUMBER, false, null),
            field("role", FieldKind.TEXT, false, null),
            field("status", FieldKind.SELECT, false, List.of("Alive", "Dead", "Unknown")),
            field("personality", FieldKind.TAGS, false, null));

    private static DocumentTypeField field(String key, FieldKind kind, boolean required,
                                           List<String> options) {
        return new DocumentTypeField(null, key, key, kind, required, options, 0);
    }

    @Test
    void acceptsValidMetadata() {
        Map<String, Object> input = Map.of(
                "age", 24,
                "role", "Hero",
                "status", "Alive",
                "personality", List.of("Curious", "Ambitious"));

        Map<String, Object> result = validator.validate(fields, input);

        assertEquals(24, result.get("age"));
        assertEquals("Hero", result.get("role"));
        assertEquals("Alive", result.get("status"));
        assertEquals(List.of("Curious", "Ambitious"), result.get("personality"));
    }

    @Test
    void trimsTextAndTags() {
        Map<String, Object> input = Map.of(
                "role", "  Hero  ",
                "personality", List.of(" Curious ", "Bold"));

        Map<String, Object> result = validator.validate(fields, input);

        assertEquals("Hero", result.get("role"));
        assertEquals(List.of("Curious", "Bold"), result.get("personality"));
    }

    @Test
    void treatsNullMetadataAsEmpty() {
        Map<String, Object> result = validator.validate(fields, null);

        assertTrue(result.isEmpty());
    }

    @Test
    void leavesOutOptionalFieldsThatAreBlank() {
        Map<String, Object> result = validator.validate(fields, Map.of("role", "   "));

        assertFalse(result.containsKey("role"));
    }

    @Test
    void rejectsUnknownField() {
        ValidationFailedException error = assertThrows(ValidationFailedException.class,
                () -> validator.validate(fields, Map.of("power", "fire")));

        assertTrue(error.getMessage().contains("power"));
    }

    @Test
    void rejectsNumberSentAsString() {
        assertThrows(ValidationFailedException.class,
                () -> validator.validate(fields, Map.of("age", "24")));
    }

    @Test
    void rejectsNonFiniteNumber() {
        assertThrows(ValidationFailedException.class,
                () -> validator.validate(fields, Map.of("age", Double.NaN)));
    }

    @Test
    void rejectsOptionThatIsNotInTheList() {
        assertThrows(ValidationFailedException.class,
                () -> validator.validate(fields, Map.of("status", "Zombie")));
    }

    @Test
    void rejectsTagsThatAreNotAList() {
        assertThrows(ValidationFailedException.class,
                () -> validator.validate(fields, Map.of("personality", "Curious")));
    }

    @Test
    void rejectsBlankTag() {
        assertThrows(ValidationFailedException.class,
                () -> validator.validate(fields,
                        Map.of("personality", List.of("Curious", "   "))));
    }

    @Test
    void rejectsTextThatIsTooLong() {
        assertThrows(ValidationFailedException.class,
                () -> validator.validate(fields, Map.of("role", "x".repeat(501))));
    }

    @Test
    void requiredTextRejectsMissingNullAndBlank() {
        List<DocumentTypeField> required = List.of(field("role", FieldKind.TEXT, true, null));
        Map<String, Object> withNull = new HashMap<>();
        withNull.put("role", null);

        assertThrows(ValidationFailedException.class,
                () -> validator.validate(required, Map.of()));
        assertThrows(ValidationFailedException.class,
                () -> validator.validate(required, withNull));
        assertThrows(ValidationFailedException.class,
                () -> validator.validate(required, Map.of("role", "   ")));
    }

    @Test
    void requiredTagsRejectEmptyList() {
        List<DocumentTypeField> required = List.of(field("personality", FieldKind.TAGS, true, null));

        assertThrows(ValidationFailedException.class,
                () -> validator.validate(required, Map.of("personality", List.of())));
    }
}