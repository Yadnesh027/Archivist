package com.archivist.document.type;

import java.util.List;

final class DefaultTemplate {

    record FieldSpec(String key, String label, FieldKind kind, boolean required,
                     List<String> options) {

        static FieldSpec of(String key, String label, FieldKind kind) {
            return new FieldSpec(key, label, kind, false, null);
        }

        static FieldSpec select(String key, String label, String... options) {
            return new FieldSpec(key, label, FieldKind.SELECT, false, List.of(options));
        }

        FieldSpec asRequired() {
            return new FieldSpec(key, label, kind, true, options);
        }
    }

    record TypeSpec(SystemKey systemKey, String name, boolean hasContent,
                    List<FieldSpec> fields) {
    }

    static final List<TypeSpec> TYPES = List.of(
        new TypeSpec(SystemKey.CHARACTER, "Character", false, List.of(
            FieldSpec.of("age", "Age", FieldKind.NUMBER),
            FieldSpec.of("gender", "Gender", FieldKind.TEXT),
            FieldSpec.of("role", "Role", FieldKind.TEXT),
            FieldSpec.of("faction", "Faction", FieldKind.TEXT),
            FieldSpec.select("status", "Status", "Alive", "Dead", "Unknown"),
            FieldSpec.of("personality", "Personality", FieldKind.TAGS),
            FieldSpec.of("background", "Background", FieldKind.LONG_TEXT),
            FieldSpec.of("abilities", "Abilities", FieldKind.TAGS),
            FieldSpec.of("arc", "Character arc", FieldKind.LONG_TEXT))),
        new TypeSpec(SystemKey.LOCATION, "Location", false, List.of(
            FieldSpec.of("description", "Description", FieldKind.LONG_TEXT),
            FieldSpec.of("geography", "Geography", FieldKind.LONG_TEXT),
            FieldSpec.of("region", "Region", FieldKind.TEXT))),
        new TypeSpec(SystemKey.CHAPTER, "Chapter", true, List.of(
            FieldSpec.of("chapter_number", "Chapter number", FieldKind.NUMBER).asRequired())),
        new TypeSpec(SystemKey.ITEM, "Item", false, List.of(
            FieldSpec.select("item_type", "Item type",
                "Weapon", "Armor", "Consumable", "Artifact", "Other"),
            FieldSpec.select("rarity", "Rarity",
                "Common", "Uncommon", "Rare", "Epic", "Legendary"),
            FieldSpec.of("description", "Description", FieldKind.LONG_TEXT),
            FieldSpec.of("properties", "Properties", FieldKind.TAGS),
            FieldSpec.of("effects", "Effects", FieldKind.TAGS),
            FieldSpec.of("origin", "Origin", FieldKind.LONG_TEXT))),
        new TypeSpec(SystemKey.NOTE, "Note", true, List.of()));

    private DefaultTemplate() {
    }
}