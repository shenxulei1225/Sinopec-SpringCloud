-- 标准文档地址列在，但目录上没有这个字段，详情认不出附件，保存也被拦住。
-- 补字段库、目录固定列和 SOP 型号分配。地址仍写在已有的 standard_pdf_url 列。
SET search_path TO dynamicbusiness;

INSERT INTO dynamic_field (
    code, name, type, description, source, status, semantic_type,
    creator, updater, tenant_id, governance_status
)
SELECT
    'standard_pdf_url',
    '标准文档',
    'TEXT',
    'SOP 标准文档地址，用于预览和下载',
    'BASE',
    1,
    'standard_pdf_url',
    'flyway-v341',
    'flyway-v341',
    1,
    'COMPANY'
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field f
    WHERE f.deleted = FALSE AND f.tenant_id = 1 AND f.code = 'standard_pdf_url'
);

INSERT INTO dynamic_entity_type_base_field (
    entity_type_code, field_code, field_name, data_type, required,
    description, type_config, sort_order, status, creator, updater, tenant_id, library_field_id
)
SELECT
    'sop',
    'standard_pdf_url',
    '标准文档',
    'TEXT',
    FALSE,
    'SOP 标准文档地址，用于预览和下载',
    '{"createVisible":false,"editVisible":false,"detailVisible":false}'::jsonb,
    950,
    1,
    'flyway-v341',
    'flyway-v341',
    1,
    f.id
FROM dynamic_field f
WHERE f.deleted = FALSE AND f.tenant_id = 1 AND f.code = 'standard_pdf_url'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_entity_type_base_field b
      WHERE b.deleted = FALSE AND b.tenant_id = 1
        AND b.entity_type_code = 'sop' AND b.field_code = 'standard_pdf_url'
  );

INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, required, sort, field_source, creator, updater, tenant_id,
    model_code, field_code, detail_visible, edit_visible, create_visible
)
SELECT
    m.id,
    f.id,
    FALSE,
    950,
    'BASE',
    'flyway-v341',
    'flyway-v341',
    1,
    m.code,
    'standard_pdf_url',
    FALSE,
    FALSE,
    FALSE
FROM dynamic_model m
JOIN dynamic_field f
  ON f.deleted = FALSE AND f.tenant_id = m.tenant_id AND f.code = 'standard_pdf_url'
WHERE m.deleted = FALSE
  AND m.tenant_id = 1
  AND m.entity_type_code = 'sop'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment a
      WHERE a.deleted = FALSE AND a.tenant_id = m.tenant_id
        AND a.model_id = m.id AND a.field_code = 'standard_pdf_url'
  );
