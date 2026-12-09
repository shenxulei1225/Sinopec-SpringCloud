-- 每个业务用自己的通知编码，配置走站内信、邮件还是短信。
-- 没有配置行就不发送，也不在运行时补一行。
CREATE TABLE IF NOT EXISTS system_notice_route (
    id            BIGSERIAL PRIMARY KEY,
    notice_code   VARCHAR(64)  NOT NULL,
    channel       VARCHAR(16)  NOT NULL,
    template_code VARCHAR(64)  NOT NULL,
    status        SMALLINT     NOT NULL DEFAULT 0,
    remark        VARCHAR(255),
    creator       VARCHAR(64)  DEFAULT '',
    create_time   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updater       VARCHAR(64)  DEFAULT '',
    update_time   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       BOOLEAN      NOT NULL DEFAULT FALSE,
    tenant_id     BIGINT       NOT NULL DEFAULT 0
);

COMMENT ON TABLE system_notice_route IS '业务通知方式。同一通知编码可以配多种方式，每种方式用自己的模板。';
COMMENT ON COLUMN system_notice_route.notice_code IS '业务通知编码。调用方只传这个编码，不传方式。';
COMMENT ON COLUMN system_notice_route.channel IS '通知方式：inbox 站内信，mail 邮件，sms 短信。';
COMMENT ON COLUMN system_notice_route.template_code IS '这一方式使用的模板编码。';
COMMENT ON COLUMN system_notice_route.status IS '0 开启，1 停用。';

CREATE UNIQUE INDEX IF NOT EXISTS uk_system_notice_route_business
    ON system_notice_route (tenant_id, notice_code, channel)
    WHERE deleted = FALSE;

-- 指派到现场工作组：现在只开站内信。邮件和短信要开时再加行，调用方不用改。
INSERT INTO system_notify_template (id, name, code, nickname, content, type, params, status, remark, creator, updater)
SELECT COALESCE((SELECT MAX(id) FROM system_notify_template), 0) + 1,
       '指派到现场工作组',
       'field_group_assigned',
       '应急指挥',
       '你被指派参加{eventName}的现场工作组，担任{role}。',
       2,
       '["eventName","role"]',
       0,
       '指派现场工作组时通知这次新加的组织架构人员',
       '1',
       '1'
WHERE NOT EXISTS (
    SELECT 1 FROM system_notify_template WHERE code = 'field_group_assigned' AND deleted = FALSE
);

INSERT INTO system_notice_route (notice_code, channel, template_code, status, remark, tenant_id, creator, updater)
SELECT 'field_group_assigned', 'inbox', 'field_group_assigned', 0, '现在只走站内信', 1, '1', '1'
WHERE NOT EXISTS (
    SELECT 1 FROM system_notice_route
    WHERE tenant_id = 1 AND notice_code = 'field_group_assigned' AND channel = 'inbox' AND deleted = FALSE
);
