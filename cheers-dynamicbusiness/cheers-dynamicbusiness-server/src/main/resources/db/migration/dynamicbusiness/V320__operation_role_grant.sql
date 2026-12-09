-- 按业务操作授权：角色能做哪本目录上的哪个业务操作。
-- 种子：已有「维护」页面授权的角色，按业务操作上的 page_codes 对应写入。
SET search_path TO dynamicbusiness;

CREATE TABLE IF NOT EXISTS dynamic_operation_role_grant (
    id               BIGSERIAL PRIMARY KEY,
    role_id          BIGINT       NOT NULL,
    entity_type_code VARCHAR(64)  NOT NULL,
    operation_code   VARCHAR(64)  NOT NULL,
    tenant_id        BIGINT       NOT NULL,
    creator          VARCHAR(64),
    create_time      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updater          VARCHAR(64),
    update_time      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    deleted          BOOLEAN      DEFAULT FALSE
);

COMMENT ON TABLE dynamic_operation_role_grant IS '角色在某本目录上的业务操作授权；本目录对该角色尚无任何行时，页面授权即可发起';

CREATE UNIQUE INDEX IF NOT EXISTS uk_dynamic_operation_role_grant
    ON dynamic_operation_role_grant (tenant_id, role_id, entity_type_code, operation_code)
    WHERE deleted = FALSE;

CREATE INDEX IF NOT EXISTS idx_dynamic_operation_role_grant_role
    ON dynamic_operation_role_grant (tenant_id, role_id)
    WHERE deleted = FALSE;

-- 页面维护权 → 该页 page_codes 里挂着的业务操作。
INSERT INTO dynamic_operation_role_grant (
    role_id, entity_type_code, operation_code, tenant_id, creator, updater, deleted
)
SELECT DISTINCT
    g.role_id,
    o.entity_type_code,
    o.operation_code,
    g.tenant_id,
    'V320',
    'V320',
    FALSE
FROM dynamic_page_role_grant g
INNER JOIN dynamic_operation o
    ON o.tenant_id = g.tenant_id
   AND o.deleted = FALSE
   AND o.page_codes IS NOT NULL
   AND TRIM(o.page_codes) <> ''
   AND (',' || REPLACE(o.page_codes, ' ', '') || ',') LIKE ('%,' || TRIM(g.page_code) || ',%')
WHERE g.deleted = FALSE
  AND g.action = 'maintain'
  AND NOT EXISTS (
      SELECT 1
      FROM dynamic_operation_role_grant x
      WHERE x.deleted = FALSE
        AND x.tenant_id = g.tenant_id
        AND x.role_id = g.role_id
        AND x.entity_type_code = o.entity_type_code
        AND x.operation_code = o.operation_code
  );
