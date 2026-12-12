package com.archivist.reference;

import com.archivist.common.ValidationFailedException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ReferenceExtractor {

    public static final int MAX_DEPTH = 50;
    public static final int MAX_NODES = 100_000;
    public static final int MAX_REFERENCE_NODES = 2_000;

    private static final String REFERENCE_TYPE = "reference";
    private static final int UUID_LENGTH = 36;

    /** Running totals for one walk through one document. */
    private static final class Walk {
        private final Map<UUID, Integer> mentions = new LinkedHashMap<>();
        private int nodesVisited;
        private int referenceNodes;
    }

    /**
     * Finds every reference node in the content and counts mentions per target.
     * Pure function: no database, no side effects.
     */
    public Map<UUID, Integer> extract(Map<String, Object> content) {
        Walk walk = new Walk();
        if (content != null) {
            visit(content, 1, walk);
        }
        return Collections.unmodifiableMap(walk.mentions);
    }

    private void visit(Object node, int depth, Walk walk) {
        if (!(node instanceof Map<?, ?> map)) {
            return;
        }
        if (depth > MAX_DEPTH) {
            throw new ValidationFailedException(
                    "Content is nested too deeply (maximum " + MAX_DEPTH + " levels)");
        }
        walk.nodesVisited++;
        if (walk.nodesVisited > MAX_NODES) {
            throw new ValidationFailedException(
                    "Content has too many nodes (maximum " + MAX_NODES + ")");
        }

        if (REFERENCE_TYPE.equals(map.get("type"))) {
            collect(map, walk);
        }

        Object children = map.get("content");
        if (children instanceof List<?> list) {
            for (Object child : list) {
                visit(child, depth + 1, walk);
            }
        }
    }

    private void collect(Map<?, ?> node, Walk walk) {
        walk.referenceNodes++;
        if (walk.referenceNodes > MAX_REFERENCE_NODES) {
            throw new ValidationFailedException(
                    "Content has too many references (maximum " + MAX_REFERENCE_NODES + ")");
        }

        Object attrs = node.get("attrs");
        Object rawId = attrs instanceof Map<?, ?> attributes ? attributes.get("targetId") : null;
        if (!(rawId instanceof String text)) {
            throw new ValidationFailedException("A reference is missing its targetId");
        }

        UUID targetId;
        try {
            if (text.length() != UUID_LENGTH) {
                throw new IllegalArgumentException("not canonical");
            }
            targetId = UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            throw new ValidationFailedException(
                    "A reference has an invalid targetId: " + shorten(text));
        }

        walk.mentions.merge(targetId, 1, Integer::sum);
    }

    private static String shorten(String value) {
        return value.length() <= 40 ? value : value.substring(0, 40) + "...";
    }
}