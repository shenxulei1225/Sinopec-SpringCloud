-- 标准作业库打开数据页要读这份编排。没有这行，页面报未配置。
-- 点分类是筛选，对象栏仍列出具体作业。不把分类本身当成作业。

INSERT INTO dynamicbusiness.dm_catalog_orchestration (
    entity_type_code, enabled, creator, updater, deleted, tenant_id, selection_source
)
SELECT 'standard_work', true, 'V370', 'V370', false, t.tenant_id, 'LIST_ROW'
FROM (
    SELECT DISTINCT tenant_id
    FROM dynamicbusiness.dynamic_entity_type
    WHERE deleted = false AND code = 'standard_work'
) t
WHERE NOT EXISTS (
    SELECT 1
    FROM dynamicbusiness.dm_catalog_orchestration own
    WHERE own.deleted = false
      AND own.tenant_id = t.tenant_id
      AND own.entity_type_code = 'standard_work'
);
