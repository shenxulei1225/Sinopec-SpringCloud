-- 收回误加的「现场办理」菜单。
-- 点顶栏「作业管理」打开作业进展。不另起一个菜单名。
-- 这一版还没记进迁移历史，所以直接改本文件。已经手工插入的行在这里删掉。
SET search_path TO dynamicbusiness;

UPDATE tenant_portal_menu
SET deleted = true,
    updater = '1',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND page_code = 'work-board';

UPDATE tenant_capability_pack
SET opened_page_codes = regexp_replace(opened_page_codes, '(^|,)work-board(,|$)', '\2', 'g'),
    updater = '1',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND pack_code = 'work-management'
  AND opened_page_codes IS NOT NULL
  AND position('work-board' IN opened_page_codes) > 0;

UPDATE dynamic_page_role_grant
SET deleted = true,
    updater = '1',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND page_code = 'work-board';
