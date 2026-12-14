package com.archivist.document.type;

import java.util.List;

final class DefaultTemplate {

    record FieldSpec(String key, String label, FieldKind kind, boolean required,
                     List<String> options, Integer previewOrder) {

        static FieldSpec of(String key, String label, FieldKind kind) {
            return new FieldSpec(key, label, kind, false, null, null);
        }

        static FieldSpec select(String key, String label, String... options) {
            return new FieldSpec(key, label, FieldKind.SELECT, false, List.of(options), null);
        }

        FieldSpec asRequired() {
            return new FieldSpec(key, label, kind, true, options, previewOrder);
        }

        /** Show this field on the hover card, in the given position (1 = first). */
        FieldSpec inPreview(int order) {
            return new FieldSpec(key, label, kind, required, options, order);
        }
    }

    record TypeSpec(SystemKey systemKey, String name, boolean hasContent,
                    List<FieldSpec> fields) {
    }

    static final List<TypeSpec> TYPES = List.of(
        new TypeSpec(SystemKey.CHARACTER, "Character", false, List.of(
            FieldSpec.of("age", "Age", FieldKind.NUMBER).inPreview(1),
            FieldSpec.of("gender", "Gender", FieldKind.TEXT),
            FieldSpec.of("role", "Role", FieldKind.TEXT).inPreview(2),
            FieldSpec.of("faction", "Faction", FieldKind.TEXT).inPreview(3),
            FieldSpec.select("status", "Status", "Alive", "Dead", "Unknown"),
            FieldSpec.of("personality", "Personality", FieldKind.TAGS),
            FieldSpec.of("background", "Background", FieldKind.LONG_TEXT),
            FieldSpec.of("abilities", "Abilities", FieldKind.TAGS),
            FieldSpec.of("arc", "Character arc", FieldKind.LONG_TEXT))),
        new TypeSpec(SystemKey.LOCATION, "Location", false, List.of(
            FieldSpec.of("description", "Description", FieldKind.LONG_TEXT).inPreview(2),
            FieldSpec.of("geography", "Geography", FieldKind.LONG_TEXT),
            FieldSpec.of("region", "Region", FieldKind.TEXT).inPreview(1))),
        new TypeSpec(SystemKey.CHAPTER, "Chapter", true, List.of(
            FieldSpec.of("chapter_number", "Chapter number", FieldKind.NUMBER)
                .asRequired().inPreview(1))),
        new TypeSpec(SystemKey.ITEM, "Item", false, List.of(
            FieldSpec.select("item_type", "Item type",
                "Weapon", "Armor", "Consumable", "Artifact", "Other").inPreview(2),
            FieldSpec.select("rarity", "Rarity",
                "Common", "Uncommon", "Rare", "Epic", "Legendary").inPreview(1),
            FieldSpec.of("description", "Description", FieldKind.LONG_TEXT),
            FieldSpec.of("properties", "Properties", FieldKind.TAGS),
            FieldSpec.of("effects", "Effects", FieldKind.TAGS),
            FieldSpec.of("origin", "Origin", FieldKind.LONG_TEXT))),
        new TypeSpec(SystemKey.NOTE, "Note", true, List.of()));

    private DefaultTemplate() {
    }
}