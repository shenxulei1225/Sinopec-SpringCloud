-- 顶栏增加「管线管理」。下面三页分别打开管线、管道、管线构筑物。
-- 只给已经有管道目录的租户开通。管廊租户不挂这一组。
-- 已经保存过菜单的租户，补上这一组和三页。租户管理员可以查看和维护。
SET search_path TO dynamicbusiness;

INSERT INTO dynamicbusiness.tenant_capability_pack (
    tenant_id, pack_code, creator, updater, deleted, opened_page_codes
)
SELECT DISTINCT e.tenant_id, 'line-management', 'V385', 'V385', false,
       'line-pipeline,line-pipe,line-structure'
FROM dynamicbusiness.dynamic_entity_type e
WHERE e.deleted = false
  AND e.code = 'pipeline_pipe'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.tenant_capability_pack own
      WHERE own.tenant_id = e.tenant_id
        AND own.pack_code = 'line-management'
        AND own.deleted = false
  );

INSERT INTO dynamicbusiness.dynamic_page_role_grant (
    role_id, page_code, action, tenant_id, creator, updater, deleted
)
SELECT r.id, p.page_code, p.action, r.tenant_id, 'V385', 'V385', false
FROM public.system_role r
JOIN dynamicbusiness.tenant_capability_pack pack
  ON pack.tenant_id = r.tenant_id AND pack.pack_code = 'line-management' AND pack.deleted = false
CROSS JOIN (
    VALUES
        ('line-pipeline', 'view'),
        ('line-pipeline', 'maintain'),
        ('line-pipe', 'view'),
        ('line-pipe', 'maintain'),
        ('line-structure', 'view'),
        ('line-structure', 'maintain')
) AS p(page_code, action)
WHERE r.deleted = false
  AND r.code = 'tenant_admin'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_page_role_grant own
      WHERE own.role_id = r.id AND own.tenant_id = r.tenant_id
        AND own.page_code = p.page_code AND own.action = p.action AND own.deleted = false
  );

INSERT INTO dynamicbusiness.dynamic_catalog_role_grant (
    role_id, registry_code, operation, creator, updater, tenant_id, subject, deleted
)
SELECT r.id, c.registry_code, op.operation, 'V385', 'V385', r.tenant_id, sub.subject, false
FROM public.system_role r
JOIN dynamicbusiness.tenant_capability_pack pack
  ON pack.tenant_id = r.tenant_id AND pack.pack_code = 'line-management' AND pack.deleted = false
CROSS JOIN (
    VALUES ('pipeline'), ('pipeline_pipe'), ('pipeline_structure')
) AS c(registry_code)
CROSS JOIN (
    VALUES ('category'), ('model'), ('entity'), ('detail')
) AS sub(subject)
CROSS JOIN (
    VALUES ('query'), ('create'), ('update'), ('delete')
) AS op(operation)
WHERE r.deleted = false
  AND r.code = 'tenant_admin'
  AND EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_entity_type e
      WHERE e.tenant_id = r.tenant_id AND e.code = c.registry_code AND e.deleted = false
  )
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.dynamic_catalog_role_grant own
      WHERE own.role_id = r.id AND own.tenant_id = r.tenant_id
        AND own.registry_code = c.registry_code AND own.subject = sub.subject
        AND own.operation = op.operation AND own.deleted = false
  );

UPDATE dynamicbusiness.tenant_portal_menu
SET sort = sort + 1, updater = 'V385', update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND parent_id IS NULL
  AND sort >= 2
  AND tenant_id IN (
      SELECT tenant_id FROM dynamicbusiness.tenant_capability_pack
      WHERE deleted = false AND pack_code = 'line-management'
  )
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.tenant_portal_menu own
      WHERE own.tenant_id = tenant_portal_menu.tenant_id
        AND own.deleted = false
        AND own.parent_id IS NULL
        AND own.page_code IS NULL
        AND own.title = '管线管理'
  );

INSERT INTO dynamicbusiness.tenant_portal_menu (
    tenant_id, parent_id, title, page_code, sort, creator, updater, deleted
)
SELECT pack.tenant_id, NULL, '管线管理', NULL, 2, 'V385', 'V385', false
FROM dynamicbusiness.tenant_capability_pack pack
WHERE pack.deleted = false
  AND pack.pack_code = 'line-management'
  AND EXISTS (
      SELECT 1 FROM dynamicbusiness.tenant_portal_menu m
      WHERE m.tenant_id = pack.tenant_id AND m.deleted = false
  )
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.tenant_portal_menu own
      WHERE own.tenant_id = pack.tenant_id AND own.deleted = false
        AND own.parent_id IS NULL AND own.page_code IS NULL AND own.title = '管线管理'
  );

INSERT INTO dynamicbusiness.tenant_portal_menu (
    tenant_id, parent_id, title, page_code, sort, creator, updater, deleted
)
SELECT parent.tenant_id, parent.id, item.title, item.page_code, item.sort,
       'V385', 'V385', false
FROM dynamicbusiness.tenant_portal_menu parent
CROSS JOIN (
    VALUES
        ('管线', 'line-pipeline', 1),
        ('管道', 'line-pipe', 2),
        ('管线构筑物', 'line-structure', 3)
) AS item(title, page_code, sort)
WHERE parent.deleted = false
  AND parent.parent_id IS NULL
  AND parent.page_code IS NULL
  AND parent.title = '管线管理'
  AND parent.creator = 'V385'
  AND NOT EXISTS (
      SELECT 1 FROM dynamicbusiness.tenant_portal_menu own
      WHERE own.tenant_id = parent.tenant_id AND own.deleted = false
        AND own.page_code = item.page_code
  );
