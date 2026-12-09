-- 「启动响应」的效果要把指挥组名单（commandOrg）和当前预案状态（currentPlanState）写进事件，
-- 但这两项没有登记成这个操作的输入。业务操作只收下登记过的输入，于是启动一律报「缺少输入 commandOrg」。
-- 这里把两项补登记为必填输入。两项都由应急指挥服务在启动时算好交来，页面不填。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.dynamic_operation o
SET extra_inputs = o.extra_inputs || add.items,
    updater = 'V337',
    update_time = CURRENT_TIMESTAMP
FROM (SELECT '[{"code":"commandOrg","name":"指挥组名单","required":true},{"code":"currentPlanState","name":"当前预案状态","required":true}]'::jsonb AS items) add
WHERE o.deleted = false
  AND o.entity_type_code = 'emergency'
  AND o.operation_code = 'start_response'
  AND NOT EXISTS (
      SELECT 1 FROM jsonb_array_elements(o.extra_inputs) x
      WHERE x ->> 'code' IN ('commandOrg', 'currentPlanState'));
