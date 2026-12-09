-- 响应步骤上的出入库挂载，以及这一次事件上的出库单。
-- 挂载写在应急预案的 local_step_modules，不写进步骤树。集团更新步骤正文时不带这一栏。
-- 出库单写在应急事件的 stock_inout_slips。装车确认通过后才改站内资源的可用数量。
-- 写法照 V336。已有同编码字段或已配上时不重复写。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.dynamic_field (
    code, name, type, unit, description, source, status, max_relations, index_strategy, options,
    provider_code, semantic_type, creator, updater, tenant_id, governance_status)
SELECT d.code, d.name, 'JSON', NULL, d.description,
       f.source, f.status, f.max_relations, f.index_strategy, NULL,
       f.provider_code, f.semantic_type, 'V342', 'V342', f.tenant_id, f.governance_status
FROM dynamicbusiness.dynamic_field f
CROSS JOIN (VALUES
    ('local_step_modules', '本地步骤模块', 'emergentcy_plan',
     '响应步骤上本地挂的模块。每一项是步骤编号和模块编号。集团步骤正文不包含这一栏。'),
    ('stock_inout_slips', '出入库单', 'emergency',
     '这一次事件上、挂了出入库的响应步骤写出的出库单。装车确认通过后才扣可用数量。')
) AS d(code, name, catalog, description)
WHERE f.deleted = false AND f.code = 'start_rules'
  AND EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_entity_type et
      WHERE et.deleted = false AND et.tenant_id = f.tenant_id AND et.code = d.catalog)
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_field x
      WHERE x.deleted = false AND x.tenant_id = f.tenant_id AND x.code = d.code);

INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
    model_id, field_id, required, is_searchable, is_filterable, is_sortable, sort, field_source,
    creator, updater, tenant_id, model_code, field_code, create_visible, edit_visible, detail_visible,
    collection_point)
SELECT m.id, f.id, false, false, false, false, 42, NULL,
       'V342', 'V342', m.tenant_id, m.code, f.code, true, true, true, false
FROM (VALUES
    ('local_step_modules', 'emergentcy_plan'),
    ('stock_inout_slips', 'emergency')
) AS d(code, catalog)
JOIN dynamicbusiness.dynamic_model m
  ON m.deleted = false AND m.entity_type_code = d.catalog
JOIN dynamicbusiness.dynamic_field f
  ON f.deleted = false AND f.tenant_id = m.tenant_id AND f.code = d.code
WHERE NOT EXISTS (
    SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment a
    WHERE a.deleted = false AND a.model_id = m.id AND a.field_code = d.code);
