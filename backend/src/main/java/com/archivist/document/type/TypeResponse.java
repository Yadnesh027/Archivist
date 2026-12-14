package com.archivist.document.type;

import java.util.List;
import java.util.UUID;

public record TypeResponse(UUID id, SystemKey systemKey, String name, boolean hasContent,
                           int sortOrder, List<Field> fields) {

    public record Field(String key, String label, FieldKind kind, boolean required,
                        List<String> options, int sortOrder, Integer previewOrder) {

        static Field from(DocumentTypeField f) {
            return new Field(f.getFieldKey(), f.getLabel(), f.getKind(), f.isRequired(),
                    f.getOptions(), f.getSortOrder(), f.getPreviewOrder());
        }
    }

    static TypeResponse from(DocumentType t, List<DocumentTypeField> fields) {
        return new TypeResponse(t.getId(), t.getSystemKey(), t.getName(), t.hasContent(),
                t.getSortOrder(), fields.stream().map(Field::from).toList());
    }
}