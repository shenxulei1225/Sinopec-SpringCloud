-- 告警目录增加「智能分析」分类（code=analysis）。
-- 巡检分析告警写入时按此编码挂分类；仅给已有 alarm 分类树的租户补行，不新建告警目录。
-- 不在此迁移挂 invoke_action 到作业许可：现网无稳定、通知安全的平台动作编码可引用；
-- invoke_action 仍由规则目录登记，配置页可从 /operation/rules 选用，单元测试覆盖提交。
SET search_path TO dynamicbusiness;

INSERT INTO dynamic_category (
    parent_id, name, code, category_type_code, level, sort, status, description,
    creator, updater, deleted, tenant_id, parent_code)
SELECT
    root.id,
    '智能分析',
    'analysis',
    'alarm',
    COALESCE(root.level, 1) + 1,
    7,
    1,
    '巡检智能分析告警',
    'flyway-v324',
    'flyway-v324',
    false,
    root.tenant_id,
    root.code
FROM dynamic_category root
WHERE root.deleted = false
  AND root.category_type_code = 'alarm'
  AND root.code = 'alarm_root'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_category own
      WHERE own.deleted = false
        AND own.tenant_id = root.tenant_id
        AND own.category_type_code = 'alarm'
        AND own.code = 'analysis');
