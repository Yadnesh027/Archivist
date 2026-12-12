package com.archivist.reference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.archivist.common.ValidationFailedException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReferenceExtractorTest {

    private final ReferenceExtractor extractor = new ReferenceExtractor();

    private final UUID arjun = UUID.randomUUID();
    private final UUID city = UUID.randomUUID();

    // ---------- tests ----------

    @Test
    void findsNothingInPlainText() {
        Map<String, Object> content = node("doc", node("paragraph", text("Just words.")));

        assertTrue(extractor.extract(content).isEmpty());
    }

    @Test
    void treatsMissingContentAsEmpty() {
        assertTrue(extractor.extract(null).isEmpty());
    }

    @Test
    void findsASingleReference() {
        Map<String, Object> content = node("doc",
                node("paragraph", text("Hello "), ref(arjun)));

        Map<UUID, Integer> result = extractor.extract(content);

        assertEquals(Map.of(arjun, 1), result);
    }

    @Test
    void countsRepeatedMentionsOfTheSameTarget() {
        Map<String, Object> content = node("doc",
                node("paragraph", ref(arjun), text(" and "), ref(arjun)),
                node("paragraph", ref(arjun)));

        assertEquals(3, extractor.extract(content).get(arjun));
    }

    @Test
    void keepsTargetsSeparateInOrderOfFirstAppearance() {
        Map<String, Object> content = node("doc",
                node("paragraph", ref(arjun), ref(city), ref(arjun)));

        Map<UUID, Integer> result = extractor.extract(content);

        assertEquals(List.of(arjun, city), new ArrayList<>(result.keySet()));
        assertEquals(2, result.get(arjun));
        assertEquals(1, result.get(city));
    }

    @Test
    void findsReferencesInsideNestedStructures() {
        Map<String, Object> content = node("doc",
                node("bulletList",
                        node("listItem",
                                node("paragraph", ref(city)))));

        assertEquals(Map.of(city, 1), extractor.extract(content));
    }

    @Test
    void onlyWalksTheContentOfNodes() {
        Map<String, Object> hidden = ref(city);
        Map<String, Object> paragraph = new HashMap<>(node("paragraph", text("x")));
        paragraph.put("attrs", hidden);

        assertTrue(extractor.extract(node("doc", paragraph)).isEmpty());
    }

    @Test
    void ignoresChildrenThatAreNotObjects() {
        Map<String, Object> content = new HashMap<>();
        content.put("type", "doc");
        content.put("content", List.of("oops", 42, ref(arjun)));

        assertEquals(Map.of(arjun, 1), extractor.extract(content));
    }

    @Test
    void rejectsAReferenceWithoutATargetId() {
        Map<String, Object> withoutAttrs = node("doc", node("paragraph", Map.of("type", "reference")));
        Map<String, Object> emptyAttrs = node("doc", node("paragraph",
                Map.of("type", "reference", "attrs", Map.of())));

        ValidationFailedException error = assertThrows(ValidationFailedException.class,
                () -> extractor.extract(withoutAttrs));
        assertTrue(error.getMessage().contains("targetId"));
        assertThrows(ValidationFailedException.class, () -> extractor.extract(emptyAttrs));
    }

    @Test
    void rejectsAnInvalidTargetId() {
        assertThrows(ValidationFailedException.class,
                () -> extractor.extract(refWithRawId("not-a-uuid")));
        assertThrows(ValidationFailedException.class,
                () -> extractor.extract(refWithRawId("1-1-1-1-1")));
    }

    @Test
    void rejectsContentThatIsNestedTooDeeply() {
        Map<String, Object> current = ref(arjun);
        for (int i = 0; i < ReferenceExtractor.MAX_DEPTH + 5; i++) {
            current = node("blockquote", current);
        }
        Map<String, Object> content = node("doc", current);

        assertThrows(ValidationFailedException.class, () -> extractor.extract(content));
    }

    @Test
    void rejectsTooManyReferences() {
        List<Object> inline = new ArrayList<>();
        for (int i = 0; i < ReferenceExtractor.MAX_REFERENCE_NODES + 1; i++) {
            inline.add(ref(UUID.randomUUID()));
        }
        Map<String, Object> content = node("doc", node("paragraph", inline.toArray()));

        assertThrows(ValidationFailedException.class, () -> extractor.extract(content));
    }

    // ---------- helpers: build small editor documents by hand ----------

    private static Map<String, Object> node(String type, Object... children) {
        return Map.of("type", type, "content", List.of(children));
    }

    private static Map<String, Object> text(String value) {
        return Map.of("type", "text", "text", value);
    }

    private static Map<String, Object> ref(UUID targetId) {
        return refWithRawIdNode(targetId.toString());
    }

    private static Map<String, Object> refWithRawIdNode(String rawId) {
        return Map.of("type", "reference",
                "attrs", Map.of("targetId", rawId, "label", "label"));
    }

    private static Map<String, Object> refWithRawId(String rawId) {
        return node("doc", node("paragraph", refWithRawIdNode(rawId)));
    }
}