-- 外部施工人员按现场花名册补性别、出生日期、职务、籍贯和进场日期。
-- 管什么：年龄按出生日期看，不另存一个会过期的年龄。点开这个人时，按人员资质上的外部施工人员编号列出他的证。
-- 不管什么：不改数据页上已经画好的筛选连线。不把证书编号抄到人身上。不按登录账号收窄作业申请里的单位。
-- 禁止：打开页面时补人、补证或补连线。

SET search_path TO dynamicbusiness;

DO $$
DECLARE
    rec record;
    v_table text;
BEGIN
    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamic_entity_type
        WHERE deleted = false AND code = 'external_worker'
    LOOP
        v_table := 'ent_external_worker_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NULL THEN
            CONTINUE;
        END IF;
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS gender varchar(16)', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS birth_date date', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS job_duty varchar(64)', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS native_place varchar(64)', v_table);
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS entry_date date', v_table);
    END LOOP;
END;
$$;

INSERT INTO dynamic_field (
    code, name, type, options, description, status, source, governance_status, creator, tenant_id
)
SELECT spec.code, spec.name, spec.type, spec.options, spec.description,
       1, 'BASE', 'COMPANY', 'V472', tenant.id
FROM (SELECT DISTINCT tenant_id AS id FROM dynamic_entity_type
      WHERE code = 'external_worker' AND deleted = false) AS tenant
CROSS JOIN (VALUES
    ('gender', '性别', 'ENUM',
     '[{"label":"男","value":"男"},{"label":"女","value":"女"}]',
     '男或女'),
    ('birth_date', '出生日期', 'DATE', NULL,
     '年龄按这一天计算，不另存年龄'),
    ('job_duty', '职务', 'TEXT', NULL,
     '在这家单位担任的职务，例如项目经理、安全员。工种仍记焊工、电工'),
    ('native_place', '籍贯', 'TEXT', NULL, '籍贯'),
    ('entry_date', '进场日期', 'DATE', NULL, '进入本次施工现场的日期')
) AS spec(code, name, type, options, description)
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field existing
    WHERE existing.tenant_id = tenant.id AND existing.code = spec.code AND existing.deleted = false
);

INSERT INTO dynamic_field (
    code, name, type, options, provider_code, description, status, source, governance_status,
    creator, tenant_id
)
SELECT 'held_person_certificates', '人员资质', 'ENTITY_REF_MULTI',
       '{"incoming":true,"targetEntityTypeCode":"person_certificate"}',
       'dynamic-entity:person_certificate',
       '列出证书上写了这个人的人员资质。编号仍在证书上',
       1, 'BASE', 'COMPANY', 'V472', tenant.id
FROM (SELECT DISTINCT tenant_id AS id FROM dynamic_entity_type
      WHERE code = 'external_worker' AND deleted = false) AS tenant
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field existing
    WHERE existing.tenant_id = tenant.id
      AND existing.code = 'held_person_certificates' AND existing.deleted = false
);

INSERT INTO dynamic_entity_type_base_field (
    entity_type_code, field_code, field_name, data_type, required, description, sort_order, status,
    creator, updater, tenant_id, library_field_id, is_searchable, is_filterable, is_sortable
)
SELECT 'external_worker', spec.field_code, spec.field_name, spec.data_type, false, spec.description,
       spec.sort_order, 1, 'V472', 'V472', field.tenant_id, field.id,
       spec.searchable, spec.filterable, spec.sortable
FROM dynamic_field field
JOIN (VALUES
    ('gender', '性别', 'ENUM', '男或女', 1, false, true, false),
    ('birth_date', '出生日期', 'DATE', '年龄按这一天计算，不另存年龄', 2, false, true, true),
    ('job_duty', '职务', 'TEXT', '在这家单位担任的职务', 4, true, false, false),
    ('native_place', '籍贯', 'TEXT', '籍贯', 7, true, false, false),
    ('entry_date', '进场日期', 'DATE', '进入本次施工现场的日期', 8, false, true, true),
    ('held_person_certificates', '人员资质', 'REF_Multi', '列出证书上写了这个人的证', 30, false, false, false)
) AS spec(field_code, field_name, data_type, description, sort_order, searchable, filterable, sortable)
  ON spec.field_code = field.code
WHERE field.deleted = false
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_type_base_field existing
      WHERE existing.tenant_id = field.tenant_id
        AND existing.entity_type_code = 'external_worker'
        AND existing.field_code = field.code
        AND existing.deleted = false
  );

UPDATE dynamic_entity_type_base_field
SET sort_order = CASE field_code
        WHEN 'gender' THEN 1
        WHEN 'birth_date' THEN 2
        WHEN 'id_document_no' THEN 3
        WHEN 'job_duty' THEN 4
        WHEN 'trade' THEN 5
        WHEN 'contact_phone' THEN 6
        WHEN 'native_place' THEN 7
        WHEN 'entry_date' THEN 8
        WHEN 'contractor_unit_id' THEN 20
        WHEN 'held_person_certificates' THEN 30
        ELSE sort_order
    END,
    updater = 'V472',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'external_worker'
  AND field_code IN (
      'gender', 'birth_date', 'id_document_no', 'job_duty', 'trade', 'contact_phone',
      'native_place', 'entry_date', 'contractor_unit_id', 'held_person_certificates'
  );

INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, required, sort, creator, updater, tenant_id, model_code, field_code,
    create_visible, edit_visible, detail_visible, field_source
)
SELECT model.id, field.id, false, spec.sort_order, 'V472', 'V472', model.tenant_id, model.code, field.code,
       spec.on_form, spec.on_form, true, 'BASE'
FROM dynamic_model model
JOIN dynamic_field field
  ON field.tenant_id = model.tenant_id AND field.deleted = false
JOIN (VALUES
    ('gender', 1, true),
    ('birth_date', 2, true),
    ('job_duty', 4, true),
    ('native_place', 7, true),
    ('entry_date', 8, true),
    ('held_person_certificates', 30, false)
) AS spec(field_code, sort_order, on_form)
  ON spec.field_code = field.code
WHERE model.deleted = false
  AND model.entity_type_code = 'external_worker'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment existing
      WHERE existing.tenant_id = model.tenant_id
        AND existing.model_id = model.id
        AND existing.field_code = field.code
        AND existing.deleted = false
  );

UPDATE dynamic_model_field_assignment AS assignment
SET sort = CASE assignment.field_code
        WHEN 'gender' THEN 1
        WHEN 'birth_date' THEN 2
        WHEN 'id_document_no' THEN 3
        WHEN 'job_duty' THEN 4
        WHEN 'trade' THEN 5
        WHEN 'contact_phone' THEN 6
        WHEN 'native_place' THEN 7
        WHEN 'entry_date' THEN 8
        WHEN 'contractor_unit_id' THEN 20
        WHEN 'held_person_certificates' THEN 30
        ELSE assignment.sort
    END,
    create_visible = CASE assignment.field_code
        WHEN 'held_person_certificates' THEN false
        WHEN 'apply_user_id' THEN false
        ELSE assignment.create_visible
    END,
    edit_visible = CASE assignment.field_code
        WHEN 'held_person_certificates' THEN false
        WHEN 'apply_user_id' THEN false
        ELSE assignment.edit_visible
    END,
    detail_visible = CASE assignment.field_code
        WHEN 'apply_user_id' THEN false
        ELSE true
    END,
    updater = 'V472',
    update_time = CURRENT_TIMESTAMP
FROM dynamic_model model
WHERE model.id = assignment.model_id
  AND model.deleted = false
  AND assignment.deleted = false
  AND (
      (model.entity_type_code = 'external_worker' AND assignment.field_code IN (
          'gender', 'birth_date', 'id_document_no', 'job_duty', 'trade', 'contact_phone',
          'native_place', 'entry_date', 'contractor_unit_id', 'held_person_certificates'
      ))
      OR assignment.field_code = 'apply_user_id'
  );

UPDATE dynamic_entity_type_base_field
SET type_config = COALESCE(type_config, '{}'::jsonb)
        || '{"createVisible":false,"editVisible":false,"detailVisible":false}'::jsonb,
    updater = 'V472',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'external_contractor'
  AND field_code = 'apply_user_id';

UPDATE platformresource.pr_component_props AS props
SET props = jsonb_set(
        props.props::jsonb,
        '{displayContent}',
        '["name","gender","birth_date","job_duty","trade"]'::jsonb
    )::text,
    updater = 'V472',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dm_data_tab_layout AS row
JOIN dynamicbusiness.dynamic_entity_type AS type
  ON type.data_layout_id = row.layout_id
 AND type.tenant_id = row.tenant_id
 AND type.deleted = false
 AND type.code = 'external_worker'
WHERE row.deleted = false
  AND row.column_kind = 'ENTITY'
  AND row.props_id = props.id
  AND row.column_meta->>'entityEntityTypeCode' = 'external_worker'
  AND props.deleted = false;

UPDATE platformresource.pr_component_props AS props
SET props = jsonb_set(
        props.props::jsonb,
        '{displayContent}',
        '["name","certificate_no","certificate_issuer","certificate_valid_until"]'::jsonb
    )::text,
    updater = 'V472',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dm_data_tab_layout AS row
JOIN dynamicbusiness.dynamic_entity_type AS type
  ON type.data_layout_id = row.layout_id
 AND type.tenant_id = row.tenant_id
 AND type.deleted = false
 AND type.code = 'person_certificate'
WHERE row.deleted = false
  AND row.column_kind = 'ENTITY'
  AND row.props_id = props.id
  AND props.deleted = false;

UPDATE platformresource.pr_component_props
SET props = jsonb_set(
        props::jsonb,
        '{refDisplayColumns,unit_personnel}',
        '["name","gender","birth_date","id_document_no","job_duty","trade","contact_phone","native_place","entry_date","contractor_unit_id","status"]'::jsonb
    )::text,
    updater = 'V472',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND props::jsonb -> 'refDisplayColumns' ? 'unit_personnel';
