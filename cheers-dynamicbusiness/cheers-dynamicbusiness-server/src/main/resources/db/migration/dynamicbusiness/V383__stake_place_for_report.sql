-- 桩上补上报要抄的地点。
-- 省、县、乡镇、村、标段、机组写在桩和测试桩上。
-- 只加栏目，不编造桩号和坐标。
SET search_path TO dynamicbusiness, public;

INSERT INTO dynamicbusiness.dynamic_field (
    code, name, type, description, source, status, provider_code, tenant_id,
    creator, updater, deleted, governance_status
)
SELECT v.code, v.name, 'TEXT', v.description, 'CUSTOM', 1, NULL, tenant.tenant_id,
       'stake-place', 'stake-place', false, 'COMPANY'
FROM (
    SELECT DISTINCT tenant_id
    FROM dynamicbusiness.dynamic_entity_type
    WHERE code = 'pipeline_structure' AND deleted = false
) tenant
CROSS JOIN (VALUES
    ('place_province', '省', '上报定位对上这根桩后，抄到初报的省。'),
    ('place_county', '县（市）', '上报定位对上这根桩后，抄到初报的县（市）。'),
    ('place_township', '乡镇', '上报定位对上这根桩后，抄到初报的乡镇。'),
    ('place_village', '村', '上报定位对上这根桩后，抄到初报的村。'),
    ('bid_section', '标段', '上报定位对上这根桩后，抄到初报的标段。'),
    ('work_crew', '机组', '上报定位对上这根桩后，抄到初报的机组。')
) AS v(code, name, description)
WHERE NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_field own
    WHERE own.tenant_id = tenant.tenant_id AND own.code = v.code AND own.deleted = false
);

INSERT INTO dynamicbusiness.dynamic_entity_type_base_field (
    entity_type_code, library_field_id, field_code, field_name, data_type, required,
    description, sort_order, status, tenant_id, creator, updater, deleted,
    is_searchable, is_filterable, is_sortable
)
SELECT
    'pipeline_structure',
    field.id,
    field.code,
    field.name,
    'TEXT',
    false,
    field.description,
    spec.sort_order,
    1,
    catalog.tenant_id,
    'stake-place',
    'stake-place',
    false,
    false,
    true,
    false
FROM dynamicbusiness.dynamic_entity_type catalog
JOIN dynamicbusiness.dynamic_field field
  ON field.tenant_id = catalog.tenant_id AND field.deleted = false
JOIN (VALUES
    ('place_province', 15),
    ('place_county', 16),
    ('place_township', 17),
    ('place_village', 18),
    ('bid_section', 19),
    ('work_crew', 22)
) AS spec(field_code, sort_order)
  ON spec.field_code = field.code
WHERE catalog.code = 'pipeline_structure' AND catalog.deleted = false
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_entity_type_base_field base
    WHERE base.tenant_id = catalog.tenant_id
      AND base.entity_type_code = 'pipeline_structure'
      AND base.field_code = field.code
      AND base.deleted = false
);

INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
    model_id, field_id, required, is_searchable, is_filterable, is_sortable, sort,
    creator, updater, deleted, tenant_id, model_code, field_code, collection_point,
    create_visible, edit_visible, detail_visible, field_source
)
SELECT
    model.id, field.id, false, false, true, false, spec.sort_order,
    'stake-place', 'stake-place', false, model.tenant_id, model.code, field.code, false,
    true, true, true, 'BASE'
FROM dynamicbusiness.dynamic_model model
JOIN dynamicbusiness.dynamic_field field
  ON field.tenant_id = model.tenant_id AND field.deleted = false
JOIN (VALUES
    ('place_province', 15),
    ('place_county', 16),
    ('place_township', 17),
    ('place_village', 18),
    ('bid_section', 19),
    ('work_crew', 22)
) AS spec(field_code, sort_order)
  ON spec.field_code = field.code
WHERE model.deleted = false
  AND model.entity_type_code = 'pipeline_structure'
  AND model.code IN ('MODEL-structure-stake', 'MODEL-structure-test-stake')
  AND NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment own
    WHERE own.tenant_id = model.tenant_id
      AND own.model_id = model.id
      AND own.field_code = field.code
      AND own.deleted = false
);

DO $$
DECLARE
    rec record;
    col text;
BEGIN
    FOR rec IN
        SELECT dedicated_table_name
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false
          AND code = 'pipeline_structure'
          AND dedicated_table_name IS NOT NULL
          AND btrim(dedicated_table_name) <> ''
    LOOP
        FOREACH col IN ARRAY ARRAY[
            'place_province', 'place_county', 'place_township',
            'place_village', 'bid_section', 'work_crew'
        ]
        LOOP
            EXECUTE format(
                'ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS %I text',
                rec.dedicated_table_name, col);
        END LOOP;
    END LOOP;
END $$;
