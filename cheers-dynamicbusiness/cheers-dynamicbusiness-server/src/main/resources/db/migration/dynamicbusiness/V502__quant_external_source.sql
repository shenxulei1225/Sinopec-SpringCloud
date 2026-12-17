-- 量化选股自己的外部数据源。一行是一个源头的名称、是否启用，以及令牌。
-- 不放邮箱账号。采集写入证券、日线和财报时再来读令牌。打开页面不写入行情。
SET search_path TO dynamicbusiness;

CREATE TABLE IF NOT EXISTS quant_external_source (
    id bigserial PRIMARY KEY,
    name character varying(64) NOT NULL,
    enabled boolean DEFAULT true NOT NULL,
    secrets text DEFAULT '{}'::text NOT NULL,
    creator character varying(64) DEFAULT ''::character varying,
    create_time timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updater character varying(64) DEFAULT ''::character varying,
    update_time timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    deleted boolean DEFAULT false NOT NULL,
    tenant_id bigint DEFAULT 0 NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_quant_external_source_name
    ON quant_external_source (tenant_id, name)
    WHERE (deleted = false);
