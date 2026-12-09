-- 预案的资源要求，以及智慧管廊应急资源分类的存量修正。口径见 docs/动态业务/应急指挥/应急指挥（权威）.md「资源要求」「资源类型」。
-- 1. 每个有应急预案目录的租户：字段库加「资源要求」（resource_requirements，JSON），配到应急预案的每个型号上。
--    写法照「启动规则」那一行。已有同编码字段或已配上时不重复写。
-- 2. 智慧管廊（租户 123）站内应急资源：
--    - V271 按预案建的分类（编码 er-plan-*）把预案要求当成了库存。分类作废，型号与这些分类的挂接作废。
--    - V274 把器材挂到这些分类时用了「分类本身就是一条记录」的绑定，一并物理删除。
--    - 11 月 3 日旧导入留下的 117 条归类，指向的器材早已作废，物理删除。
--    - 分类栏标题由「应急预案」改为「资源类型」。资源类型由用户自己建，本脚本不建分类，也不替器材归类。
-- 3. 智慧管廊外部救援资源：V277～V282 用了「分类本身就是一条记录」的绑定挂医院、消防、公安。改成归类，再删掉绑定。
-- 物理表不存在的环境跳过对应步骤。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.dynamic_field (
    code, name, type, unit, description, source, status, max_relations, index_strategy, options,
    provider_code, semantic_type, creator, updater, tenant_id, governance_status)
SELECT 'resource_requirements', '资源要求', 'JSON', NULL,
       '这份预案要求具备的资源。每行：资源类型（站内应急资源的分类编号）、数量、单位。不分场站。',
       f.source, f.status, f.max_relations, f.index_strategy, NULL,
       f.provider_code, f.semantic_type, 'V333', 'V333', f.tenant_id, f.governance_status
FROM dynamicbusiness.dynamic_field f
WHERE f.deleted = false AND f.code = 'start_rules'
  AND EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_entity_type et
      WHERE et.deleted = false AND et.tenant_id = f.tenant_id AND et.code = 'emergentcy_plan')
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_field x
      WHERE x.deleted = false AND x.tenant_id = f.tenant_id AND x.code = 'resource_requirements');

INSERT INTO dynamicbusiness.dynamic_model_field_assignment (
    model_id, field_id, required, is_searchable, is_filterable, is_sortable, sort, field_source,
    creator, updater, tenant_id, model_code, field_code, create_visible, edit_visible, detail_visible,
    collection_point)
SELECT m.id, f.id, false, false, false, false, 40, NULL,
       'V333', 'V333', m.tenant_id, m.code, 'resource_requirements', true, true, true, false
FROM dynamicbusiness.dynamic_model m
JOIN dynamicbusiness.dynamic_field f
  ON f.deleted = false AND f.tenant_id = m.tenant_id AND f.code = 'resource_requirements'
WHERE m.deleted = false AND m.entity_type_code = 'emergentcy_plan'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_model_field_assignment a
      WHERE a.deleted = false AND a.model_id = m.id AND a.field_code = 'resource_requirements');

UPDATE dynamicbusiness.dynamic_model_category_relation r
SET deleted = true, updater = 'V333', update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dynamic_category c
WHERE r.deleted = false AND r.category_id = c.id
  AND c.tenant_id = 123 AND c.category_type_code = 'emergency_resource' AND c.code LIKE 'er-plan-%';

UPDATE dynamicbusiness.dynamic_category
SET deleted = true, updater = 'V333', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND tenant_id = 123
  AND category_type_code = 'emergency_resource' AND code LIKE 'er-plan-%';

UPDATE dynamicbusiness.dm_data_tab_layout
SET column_meta = jsonb_set(column_meta, '{label}', '"资源类型"'),
    updater = 'V333', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND tenant_id = 123 AND entity_type_code = 'emergency_resource'
  AND column_kind = 'CATEGORY' AND column_meta ->> 'label' = '应急预案';

DO $$
BEGIN
    IF to_regclass('dynamicbusiness.dynamic_model_category_relation_t123') IS NOT NULL THEN
        UPDATE dynamicbusiness.dynamic_model_category_relation_t123 r
        SET deleted = true, updater = 'V333', update_time = CURRENT_TIMESTAMP
        FROM dynamicbusiness.dynamic_category c
        WHERE r.deleted = false AND r.category_id = c.id
          AND c.tenant_id = 123 AND c.category_type_code = 'emergency_resource' AND c.code LIKE 'er-plan-%';
    END IF;

    IF to_regclass('dynamicbusiness.dynamic_category_entity_link_t123') IS NOT NULL THEN
        DELETE FROM dynamicbusiness.dynamic_category_entity_link_t123
        WHERE tenant_id = 123 AND entity_type_code = 'emergency_resource';
    END IF;

    IF to_regclass('dynamicbusiness.dynamic_entity_category_relation_t123') IS NOT NULL
       AND to_regclass('dynamicbusiness.ent_emergency_resource_t123') IS NOT NULL THEN
        DELETE FROM dynamicbusiness.dynamic_entity_category_relation_t123 r
        WHERE r.tenant_id = 123 AND r.entity_type_code = 'emergency_resource'
          AND EXISTS (
              SELECT 1 FROM dynamicbusiness.ent_emergency_resource_t123 e
              WHERE e.id = r.entity_id AND e.deleted = true);
    END IF;

    IF to_regclass('dynamicbusiness.dynamic_category_entity_link_t123') IS NOT NULL
       AND to_regclass('dynamicbusiness.dynamic_entity_category_relation_t123') IS NOT NULL THEN
        INSERT INTO dynamicbusiness.dynamic_entity_category_relation_t123 (
            entity_id, category_id, entity_type_code, sort, creator, updater, tenant_id, domain)
        SELECT l.entity_id, l.category_id, l.entity_type_code, 0, 'V333', 'V333', l.tenant_id, l.domain
        FROM dynamicbusiness.dynamic_category_entity_link_t123 l
        WHERE l.deleted = false AND l.tenant_id = 123 AND l.entity_type_code = 'external_rescue_resource'
          AND NOT EXISTS (
              SELECT 1 FROM dynamicbusiness.dynamic_entity_category_relation_t123 r
              WHERE r.tenant_id = l.tenant_id AND r.entity_type_code = l.entity_type_code
                AND r.entity_id = l.entity_id AND r.category_id = l.category_id);

        DELETE FROM dynamicbusiness.dynamic_category_entity_link_t123
        WHERE tenant_id = 123 AND entity_type_code = 'external_rescue_resource';
    END IF;
END $$;
