-- 顶栏「应急」增加「应急事件接报」。值班室用这一页填写新事件。
-- 已保存菜单的租户，把这一项放在应急事件列表后面。
-- 已经勾过页面明细的应急包，把新页面补进开通清单。
-- 已有应急事件列表查看权的角色，补上这一页的接报。
SET search_path TO dynamicbusiness;

UPDATE tenant_capability_pack
SET opened_page_codes = opened_page_codes || ',emergency-event-intake',
    updater = '1',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND pack_code = 'emergency'
  AND opened_page_codes IS NOT NULL
  AND opened_page_codes <> ''
  AND position('emergency-event-intake' IN opened_page_codes) = 0;

UPDATE tenant_portal_menu AS child
SET sort = child.sort + 1,
    updater = '1',
    update_time = CURRENT_TIMESTAMP
WHERE child.deleted = false
  AND EXISTS (
      SELECT 1
      FROM tenant_portal_menu parent
      JOIN tenant_portal_menu event_list
        ON event_list.deleted = false
       AND event_list.tenant_id = parent.tenant_id
       AND event_list.parent_id = parent.id
       AND event_list.page_code = 'emergency-event'
      WHERE parent.deleted = false
        AND parent.id = child.parent_id
        AND parent.tenant_id = child.tenant_id
        AND parent.title = '应急'
        AND (parent.page_code IS NULL OR parent.page_code = '')
        AND child.sort > event_list.sort
        AND NOT EXISTS (
            SELECT 1
            FROM tenant_portal_menu existing
            WHERE existing.deleted = false
              AND existing.tenant_id = parent.tenant_id
              AND existing.page_code = 'emergency-event-intake'
        )
  );

INSERT INTO tenant_portal_menu (
    tenant_id, parent_id, title, page_code, sort, creator, updater, deleted
)
SELECT p.tenant_id,
       p.id,
       '应急事件接报',
       'emergency-event-intake',
       COALESCE(
           (
               SELECT event_list.sort + 1
               FROM tenant_portal_menu event_list
               WHERE event_list.deleted = false
                 AND event_list.tenant_id = p.tenant_id
                 AND event_list.parent_id = p.id
                 AND event_list.page_code = 'emergency-event'
               LIMIT 1
           ),
           COALESCE((
               SELECT MAX(c.sort) + 1
               FROM tenant_portal_menu c
               WHERE c.deleted = false
                 AND c.parent_id = p.id
           ), 0)
       ),
       '1',
       '1',
       false
FROM tenant_portal_menu p
WHERE p.deleted = false
  AND p.title = '应急'
  AND (p.page_code IS NULL OR p.page_code = '')
  AND NOT EXISTS (
      SELECT 1
      FROM tenant_portal_menu x
      WHERE x.deleted = false
        AND x.tenant_id = p.tenant_id
        AND x.page_code = 'emergency-event-intake'
  );

INSERT INTO dynamic_page_role_grant (
    role_id, page_code, action, creator, updater, tenant_id
)
SELECT DISTINCT g.role_id, 'emergency-event-intake', 'view', '1', '1', g.tenant_id
FROM dynamic_page_role_grant g
WHERE g.deleted = false
  AND g.page_code = 'emergency-event'
  AND g.action = 'view'
  AND NOT EXISTS (
      SELECT 1
      FROM dynamic_page_role_grant x
      WHERE x.deleted = false
        AND x.role_id = g.role_id
        AND x.page_code = 'emergency-event-intake'
        AND x.action = 'view'
        AND x.tenant_id = g.tenant_id
  );
