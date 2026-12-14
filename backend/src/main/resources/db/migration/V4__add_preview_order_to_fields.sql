-- Which fields appear on the hover card, and in which position.
-- NULL means "not shown on the card".
ALTER TABLE document_type_fields
    ADD COLUMN preview_order INTEGER
        CHECK (preview_order IS NULL OR preview_order > 0);

-- Backfill: projects created before this migration get the same card layout
-- as new projects. Matched by the built-in type (system_key) and the field's
-- stable key, so renamed labels or types do not matter.
UPDATE document_type_fields AS f
SET preview_order = p.position_in_card
FROM document_types AS t,
     (VALUES
        ('CHARACTER', 'age',            1),
        ('CHARACTER', 'role',           2),
        ('CHARACTER', 'faction',        3),
        ('LOCATION',  'region',         1),
        ('LOCATION',  'description',    2),
        ('ITEM',      'rarity',         1),
        ('ITEM',      'item_type',      2),
        ('CHAPTER',   'chapter_number', 1)
     ) AS p(system_key, field_key, position_in_card)
WHERE f.type_id = t.id
  AND t.system_key = p.system_key
  AND f.field_key = p.field_key
  AND f.preview_order IS NULL;