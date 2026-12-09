-- 顶栏「管道」改称「管网管理」。页面仍是原来的三维场景，编码不变。
-- 管线和管线构筑物仍是各自的数据目录。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.tenant_portal_menu
SET title = '管网管理', updater = 'V386', update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND page_code = 'line-pipe'
  AND title = '管道';
