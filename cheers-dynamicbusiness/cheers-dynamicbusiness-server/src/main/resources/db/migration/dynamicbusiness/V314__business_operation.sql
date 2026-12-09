-- 业务操作：挂在目录上，规定怎样修改一条记录。取代 V202 的办事状态引擎。
-- 术语见 docs/治理机制/能力体系/术语对照与命名决议-业务操作与执行动作-20261127.md。
--
-- dynamic_operation：一本目录的一个业务操作一行。编码 create / update / delete 是默认操作，
--   每本目录天然都有，只有要挂条件、效果或记录句子时才写一行。
-- dynamic_operation_log：每提交一次业务操作留下的一行，进度和审计都读它。
--
-- 本迁移一次性完成：建表；为模板租户和已有这些目录的租户写报修业务操作、
-- 执行动作与作业管理三本目录的默认操作；把旧进度搬进业务操作记录；删除旧表。
-- 新租户开通时，随目录第一次插入从模板租户复制（TenantCapabilityPackServiceImpl）。
SET search_path TO dynamicbusiness;

CREATE TABLE IF NOT EXISTS dynamic_operation (
    id               BIGSERIAL PRIMARY KEY,
    entity_type_code VARCHAR(64)  NOT NULL,
    operation_code   VARCHAR(64)  NOT NULL,
    operation_name   VARCHAR(64)  NOT NULL,
    state_field      VARCHAR(64)  NOT NULL DEFAULT '',
    from_states      VARCHAR(512) NOT NULL DEFAULT '',
    to_state         VARCHAR(64)  NOT NULL DEFAULT '',
    editable_fields  JSONB        NOT NULL DEFAULT '[]'::jsonb,
    extra_inputs     JSONB        NOT NULL DEFAULT '[]'::jsonb,
    criteria         JSONB        NOT NULL DEFAULT '[]'::jsonb,
    effects          JSONB        NOT NULL DEFAULT '[]'::jsonb,
    log_template     VARCHAR(512) NOT NULL DEFAULT '',
    page_codes       VARCHAR(512) NOT NULL DEFAULT '',
    page_action      VARCHAR(64)  NOT NULL DEFAULT '',
    sort_no          INT          NOT NULL DEFAULT 0,
    creator          VARCHAR(64)  DEFAULT '',
    create_time      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updater          VARCHAR(64)  DEFAULT '',
    update_time      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted          BOOLEAN      NOT NULL DEFAULT FALSE,
    tenant_id        BIGINT       NOT NULL DEFAULT 0
);

COMMENT ON TABLE dynamic_operation IS '业务操作定义。create/update/delete 为默认操作，只在挂条件、效果或记录句子时存一行';
COMMENT ON COLUMN dynamic_operation.state_field IS '这个操作推进的状态字段编码；空表示不看也不改状态';
COMMENT ON COLUMN dynamic_operation.from_states IS '允许发起的当前状态，逗号分隔；state_field 非空时必填';
COMMENT ON COLUMN dynamic_operation.to_state IS '做完后的状态；空表示状态不变，只留记录';
COMMENT ON COLUMN dynamic_operation.editable_fields IS '用户可改的本记录字段，JSON 数组 [{"field":"编码","required":true|false}]；表单按记录型号算，这里只声明哪些可改';
COMMENT ON COLUMN dynamic_operation.extra_inputs IS '不落在本记录上的额外输入，JSON 数组 [{"code":"编码","name":"名称","required":true|false}]';
COMMENT ON COLUMN dynamic_operation.criteria IS '条件，JSON 数组，每项 {"rule":规则编码, 参数…}；公共参数 when、whenFilled（列出的字段都非空才核对）、message';
COMMENT ON COLUMN dynamic_operation.effects IS '效果，JSON 数组，格式同 criteria，按顺序执行';
COMMENT ON COLUMN dynamic_operation.log_template IS '业务操作记录的句子；{操作人} 为当前登录人，{编码} 取提交的输入；空表示不留记录';
COMMENT ON COLUMN dynamic_operation.page_codes IS '可以发起这个操作的页面，逗号分隔；任一页面勾了 page_action 即可';

CREATE UNIQUE INDEX IF NOT EXISTS uk_dynamic_operation
    ON dynamic_operation (tenant_id, entity_type_code, operation_code)
    WHERE deleted = FALSE;

CREATE TABLE IF NOT EXISTS dynamic_operation_log (
    id               BIGSERIAL PRIMARY KEY,
    entity_type_code VARCHAR(64)  NOT NULL,
    entity_id        BIGINT       NOT NULL,
    operation_code   VARCHAR(64)  NOT NULL,
    occurred_at      TIMESTAMP    NOT NULL,
    sentence         VARCHAR(512) NOT NULL,
    to_state         VARCHAR(64)  NOT NULL DEFAULT '',
    operator_user_id BIGINT,
    creator          VARCHAR(64)  DEFAULT '',
    create_time      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updater          VARCHAR(64)  DEFAULT '',
    update_time      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted          BOOLEAN      NOT NULL DEFAULT FALSE,
    tenant_id        BIGINT       NOT NULL DEFAULT 0
);

COMMENT ON TABLE dynamic_operation_log IS '业务操作记录：每提交一次业务操作一行';

CREATE INDEX IF NOT EXISTS idx_dynamic_operation_log_entity
    ON dynamic_operation_log (tenant_id, entity_type_code, entity_id, occurred_at)
    WHERE deleted = FALSE;

-- 定义写给模板租户 1，以及已经有该目录的租户。
-- 规则都是平台标准规则加参数；只有 action_model_valid（要问智能分析服务）是业务模块登记的计算检查。
-- 派工用标准效果 create_linked_record 在工单目录建维修工单。
WITH defs(entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
          editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no) AS (
    VALUES
    ('maintanance', 'create', '上报', '', '', '', '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '上报 {操作人}', '', '', 0),
    ('maintanance', 'accept', '受理', 'handle_status', 'submitted,need_info', 'accepted', '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[{"rule":"set_now","field":"handle_time"}]'::jsonb, '受理 {操作人}', 'repair-accept', 'maintain', 1),
    ('maintanance', 'reject', '驳回', 'handle_status', 'submitted,need_info', 'rejected', '[]'::jsonb, '[{"code":"remark","name":"说明","required":true}]'::jsonb, '[]'::jsonb, '[{"rule":"copy_input","input":"remark","field":"handle_remark"}]'::jsonb, '已驳回：{remark}', 'repair-accept', 'maintain', 2),
    ('maintanance', 'need_info', '回退', 'handle_status', 'submitted,need_info,accepted', 'need_info', '[]'::jsonb, '[{"code":"remark","name":"回退原因","required":true}]'::jsonb, '[]'::jsonb, '[{"rule":"copy_input","input":"remark","field":"handle_remark"}]'::jsonb, '已回退：{remark}', 'repair-accept', 'maintain', 3),
    ('maintanance', 'resubmit', '交回', 'handle_status', 'need_info', 'submitted', '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '[]'::jsonb, '已补充材料', 'repair-request', 'maintain', 4),
    ('maintanance', 'dispatch', '派工', 'handle_status', 'accepted', 'dispatched', '[]'::jsonb,
     '[{"code":"workContent","name":"工作内容","required":true},{"code":"teamId","name":"班组","required":true},{"code":"handlingTime","name":"执行时间","required":true},{"code":"assigneeUserId","name":"执行人","required":false},{"code":"title","name":"标题","required":false}]'::jsonb,
     '[]'::jsonb,
     '[{"rule":"create_linked_record","catalog":"work_order","modelCode":"work_order_repair","carry":{"facility_id":"facility_id","work_order_equipment":"equipment_id","work_order_fault_phenomenon":"phenomenon","work_order_repair_request":"$entityId"},"fromInputs":{"work_order_content":"workContent","work_order_team":"teamId","work_order_assignee":"assigneeUserId","work_order_handle_time":"handlingTime"},"set":{"work_order_status":"DISPATCHED"},"backReference":"work_order_id","nameFrom":"title"}]'::jsonb,
     '{handlerName} 预计于 {handlingTime}处理', 'repair-accept', 'maintain', 5),
    ('maintanance', 'note_claimed', '记录领走', 'handle_status', 'dispatched', '', '[]'::jsonb, '[{"code":"workOrderId","name":"工单","required":true},{"code":"personName","name":"人员","required":true}]'::jsonb, '[{"rule":"input_matches_field","input":"workOrderId","field":"work_order_id","message":"这张工单不是这张报修派出去的"}]'::jsonb, '[]'::jsonb, '已由{personName}领走', 'work-order-center,work-order-execute', 'maintain', 6),
    ('maintanance', 'note_reassigned', '记录改派', 'handle_status', 'dispatched', '', '[]'::jsonb, '[{"code":"workOrderId","name":"工单","required":true},{"code":"personName","name":"人员","required":true}]'::jsonb, '[{"rule":"input_matches_field","input":"workOrderId","field":"work_order_id","message":"这张工单不是这张报修派出去的"}]'::jsonb, '[]'::jsonb, '已改派给{personName}', 'work-order-center,work-order-execute', 'maintain', 7),
    ('maintanance', 'note_started', '记录开工', 'handle_status', 'dispatched', '', '[]'::jsonb, '[{"code":"workOrderId","name":"工单","required":true}]'::jsonb, '[{"rule":"input_matches_field","input":"workOrderId","field":"work_order_id","message":"这张工单不是这张报修派出去的"}]'::jsonb, '[]'::jsonb, '已开始维修', 'work-order-execute', 'maintain', 8),
    ('maintanance', 'close', '完工关闭', 'handle_status', 'dispatched', 'closed', '[]'::jsonb, '[{"code":"workOrderId","name":"工单","required":true}]'::jsonb, '[{"rule":"input_matches_field","input":"workOrderId","field":"work_order_id","message":"这张工单不是这张报修派出去的"}]'::jsonb, '[]'::jsonb, '维修已完工，已关闭', 'work-order-execute', 'maintain', 9),
    ('action', 'create', '新建', '', '', '', '[]'::jsonb, '[]'::jsonb, '[{"rule":"action_model_valid"}]'::jsonb, '[{"rule":"model_default","field":"action_domain","onlyWhenModelChanged":true}]'::jsonb, '', '', '', 0),
    ('action', 'update', '修改', '', '', '', '[]'::jsonb, '[]'::jsonb, '[{"rule":"action_model_valid"}]'::jsonb, '[{"rule":"model_default","field":"action_domain","onlyWhenModelChanged":true}]'::jsonb, '', '', '', 1),
    ('person_certificate', 'create', '新建', '', '', '', '[]'::jsonb, '[]'::jsonb, '[
{"rule":"value_in","field":"holder_kind","values":["内部人员","外部施工人员"],"message":"请选择持证人是内部人员还是外部施工人员"},
{"rule":"required","field":"internal_user_id","when":{"holder_kind":"内部人员"},"message":"内部人员只填写组织里的持证人"},
{"rule":"empty","field":"external_worker_id","when":{"holder_kind":"内部人员"},"message":"内部人员只填写组织里的持证人"},
{"rule":"required","field":"external_worker_id","when":{"holder_kind":"外部施工人员"},"message":"外部施工人员只填写外部施工人员名册里的持证人"},
{"rule":"empty","field":"internal_user_id","when":{"holder_kind":"外部施工人员"},"message":"外部施工人员只填写外部施工人员名册里的持证人"},
{"rule":"reference_exists","field":"internal_user_id","catalog":"user_account","message":"所选持证人不存在"},
{"rule":"reference_exists","field":"external_worker_id","catalog":"external_worker","message":"所选持证人不存在"},
{"rule":"unique","fields":["model_id","holder_kind","internal_user_id","external_worker_id"],"activeDateField":"certificate_valid_until","message":"这个人已经有一张未过期的同种证书。换证时先把旧证到期日改到已过期"}
]'::jsonb, '[{"rule":"model_default","field":"certificate_work_range","required":true,"values":["焊接","动火","高处","受限空间","吊装"],"message":"这个证书类型没有写准许的作业"}]'::jsonb, '', '', '', 0),
    ('person_certificate', 'update', '修改', '', '', '', '[]'::jsonb, '[]'::jsonb, '[
{"rule":"value_in","field":"holder_kind","values":["内部人员","外部施工人员"],"message":"请选择持证人是内部人员还是外部施工人员"},
{"rule":"required","field":"internal_user_id","when":{"holder_kind":"内部人员"},"message":"内部人员只填写组织里的持证人"},
{"rule":"empty","field":"external_worker_id","when":{"holder_kind":"内部人员"},"message":"内部人员只填写组织里的持证人"},
{"rule":"required","field":"external_worker_id","when":{"holder_kind":"外部施工人员"},"message":"外部施工人员只填写外部施工人员名册里的持证人"},
{"rule":"empty","field":"internal_user_id","when":{"holder_kind":"外部施工人员"},"message":"外部施工人员只填写外部施工人员名册里的持证人"},
{"rule":"reference_exists","field":"internal_user_id","catalog":"user_account","message":"所选持证人不存在"},
{"rule":"reference_exists","field":"external_worker_id","catalog":"external_worker","message":"所选持证人不存在"},
{"rule":"unique","fields":["model_id","holder_kind","internal_user_id","external_worker_id"],"activeDateField":"certificate_valid_until","message":"这个人已经有一张未过期的同种证书。换证时先把旧证到期日改到已过期"}
]'::jsonb, '[{"rule":"model_default","field":"certificate_work_range","required":true,"values":["焊接","动火","高处","受限空间","吊装"],"message":"这个证书类型没有写准许的作业"}]'::jsonb, '', '', '', 1),
    ('external_worker', 'create', '新建', '', '', '', '[]'::jsonb, '[]'::jsonb, '[{"rule":"required","field":"id_document_no","message":"请填写证件号"},
 {"rule":"unique","fields":["id_document_no"],"message":"这个证件号已经有一名外部施工人员"}]'::jsonb, '[]'::jsonb, '', '', '', 0),
    ('external_worker', 'update', '修改', '', '', '', '[]'::jsonb, '[]'::jsonb, '[{"rule":"required","field":"id_document_no","message":"请填写证件号"},
 {"rule":"unique","fields":["id_document_no"],"message":"这个证件号已经有一名外部施工人员"}]'::jsonb, '[]'::jsonb, '', '', '', 1),
    ('repair_field_record', 'create', '新建', '', '', '', '[]'::jsonb, '[]'::jsonb, '[
{"rule":"value_in","field":"welder_holder_kind","values":["内部人员","外部施工人员"],"when":{"record_kind":"焊接"},"message":"请选择焊工是内部人员还是外部施工人员"},
{"rule":"required","field":"welder_internal_user_id","when":{"record_kind":"焊接","welder_holder_kind":"内部人员"},"message":"内部人员只填写组织里的焊工"},
{"rule":"empty","field":"welder_external_worker_id","when":{"record_kind":"焊接","welder_holder_kind":"内部人员"},"message":"内部人员只填写组织里的焊工"},
{"rule":"required","field":"welder_external_worker_id","when":{"record_kind":"焊接","welder_holder_kind":"外部施工人员"},"message":"外部施工人员只填写外部施工人员名册里的焊工"},
{"rule":"empty","field":"welder_internal_user_id","when":{"record_kind":"焊接","welder_holder_kind":"外部施工人员"},"message":"外部施工人员只填写外部施工人员名册里的焊工"},
{"rule":"reference_exists","field":"welder_internal_user_id","catalog":"user_account","when":{"record_kind":"焊接"},"message":"所选焊工不存在"},
{"rule":"reference_exists","field":"welder_external_worker_id","catalog":"external_worker","when":{"record_kind":"焊接"},"message":"所选焊工不存在"},
{"rule":"related_record_exists","catalog":"person_certificate","match":{"holder_kind":"welder_holder_kind","internal_user_id":"welder_internal_user_id","external_worker_id":"welder_external_worker_id"},"equals":{"certificate_work_range":"焊接"},"activeDateField":"certificate_valid_until","when":{"record_kind":"焊接"},"message":"这名焊工没有未过期的焊工证"}
]'::jsonb, '[]'::jsonb, '', '', '', 0),
    ('repair_field_record', 'update', '修改', '', '', '', '[]'::jsonb, '[]'::jsonb, '[
{"rule":"value_in","field":"welder_holder_kind","values":["内部人员","外部施工人员"],"when":{"record_kind":"焊接"},"message":"请选择焊工是内部人员还是外部施工人员"},
{"rule":"required","field":"welder_internal_user_id","when":{"record_kind":"焊接","welder_holder_kind":"内部人员"},"message":"内部人员只填写组织里的焊工"},
{"rule":"empty","field":"welder_external_worker_id","when":{"record_kind":"焊接","welder_holder_kind":"内部人员"},"message":"内部人员只填写组织里的焊工"},
{"rule":"required","field":"welder_external_worker_id","when":{"record_kind":"焊接","welder_holder_kind":"外部施工人员"},"message":"外部施工人员只填写外部施工人员名册里的焊工"},
{"rule":"empty","field":"welder_internal_user_id","when":{"record_kind":"焊接","welder_holder_kind":"外部施工人员"},"message":"外部施工人员只填写外部施工人员名册里的焊工"},
{"rule":"reference_exists","field":"welder_internal_user_id","catalog":"user_account","when":{"record_kind":"焊接"},"message":"所选焊工不存在"},
{"rule":"reference_exists","field":"welder_external_worker_id","catalog":"external_worker","when":{"record_kind":"焊接"},"message":"所选焊工不存在"},
{"rule":"related_record_exists","catalog":"person_certificate","match":{"holder_kind":"welder_holder_kind","internal_user_id":"welder_internal_user_id","external_worker_id":"welder_external_worker_id"},"equals":{"certificate_work_range":"焊接"},"activeDateField":"certificate_valid_until","when":{"record_kind":"焊接"},"message":"这名焊工没有未过期的焊工证"}
]'::jsonb, '[]'::jsonb, '', '', '', 1)
), tenants AS (
    SELECT DISTINCT d.entity_type_code, t.tenant_id
    FROM (SELECT DISTINCT entity_type_code FROM defs) d
    CROSS JOIN LATERAL (
        SELECT 1::BIGINT AS tenant_id
        UNION
        SELECT et.tenant_id FROM dynamic_entity_type et
        WHERE et.deleted = FALSE AND et.code = d.entity_type_code
    ) t
)
INSERT INTO dynamic_operation (
    entity_type_code, operation_code, operation_name, state_field, from_states, to_state,
    editable_fields, extra_inputs, criteria, effects, log_template, page_codes, page_action, sort_no,
    creator, updater, tenant_id)
SELECT defs.entity_type_code, defs.operation_code, defs.operation_name, defs.state_field, defs.from_states,
       defs.to_state, defs.editable_fields, defs.extra_inputs, defs.criteria, defs.effects, defs.log_template,
       defs.page_codes, defs.page_action, defs.sort_no, 'flyway-v314', 'flyway-v314', tenants.tenant_id
FROM defs
JOIN tenants ON tenants.entity_type_code = defs.entity_type_code
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_operation own
    WHERE own.deleted = FALSE AND own.tenant_id = tenants.tenant_id
      AND own.entity_type_code = defs.entity_type_code AND own.operation_code = defs.operation_code);

-- 旧进度按句子对应到业务操作。报修和工单各自的说法不同。
-- 没有旧台账轨迹表时跳过（新库或已迁完）；有表才搬日志并校验。
DO $$
BEGIN
    IF to_regclass('dynamicbusiness.dynamic_ledger_state_trace') IS NULL THEN
        RAISE NOTICE 'V314: dynamic_ledger_state_trace 不存在，跳过旧进度迁移';
    ELSE
        INSERT INTO dynamic_operation_log (
            entity_type_code, entity_id, operation_code, occurred_at, sentence, to_state, operator_user_id,
            creator, create_time, updater, update_time, deleted, tenant_id)
        SELECT tr.entity_type_code, tr.entity_id,
               CASE
                   WHEN tr.entity_type_code = 'work_order' AND tr.sentence LIKE '%预计%处理' THEN 'create'
                   WHEN tr.entity_type_code = 'work_order' AND tr.sentence = '已开始维修' THEN 'start'
                   WHEN tr.entity_type_code = 'work_order' AND tr.sentence = '维修已完工' THEN 'complete'
                   WHEN tr.sentence LIKE '上报%' OR tr.sentence = '已上报' THEN 'create'
                   WHEN tr.sentence LIKE '受理%' OR tr.sentence = '已受理' THEN 'accept'
                   WHEN tr.sentence LIKE '已驳回%' THEN 'reject'
                   WHEN tr.sentence LIKE '已回退%' OR tr.sentence LIKE '待补充%' THEN 'need_info'
                   WHEN tr.sentence = '已补充材料' THEN 'resubmit'
                   WHEN tr.sentence LIKE '已由%领走' THEN 'note_claimed'
                   WHEN tr.sentence LIKE '已改派给%' THEN 'note_reassigned'
                   WHEN tr.sentence = '已开始维修' THEN 'note_started'
                   WHEN tr.sentence IN ('维修已完工', '已关闭') THEN 'close'
                   WHEN tr.sentence LIKE '%预计%处理' THEN 'dispatch'
                   ELSE 'unmapped'
               END,
               tr.occurred_at, tr.sentence,
               CASE WHEN tr.sentence = '维修已完工' THEN '' ELSE tr.to_state END,
               CASE WHEN tr.creator ~ '^[0-9]+$' THEN tr.creator::BIGINT ELSE NULL END,
               tr.creator, tr.create_time, tr.updater, tr.update_time, tr.deleted, tr.tenant_id
        FROM dynamic_ledger_state_trace tr;

        IF EXISTS (SELECT 1 FROM dynamic_operation_log WHERE operation_code = 'unmapped') THEN
            RAISE EXCEPTION '旧进度里有认不出操作的句子，先补对应规则再迁移';
        END IF;
    END IF;

    DROP TABLE IF EXISTS dynamic_ledger_transition;
    DROP TABLE IF EXISTS dynamic_ledger_state;
    DROP TABLE IF EXISTS dynamic_ledger_state_machine;
    DROP TABLE IF EXISTS dynamic_ledger_state_trace;
END $$;
