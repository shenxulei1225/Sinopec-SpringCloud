-- 信息上报提交时，把这一次勾选的发送对象原样写进事件脉络。
-- 名单仍来自预案上的信息上报安排。这里只让已有的「上报信息」收下这一项。

SET search_path TO dynamicbusiness;

UPDATE dynamic_operation
SET extra_inputs = coalesce(extra_inputs, '[]'::jsonb) || '[{"code":"recipients","name":"发送对象","required":false}]'::jsonb,
    updater = 'V482',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND operation_code = 'submit_report'
  AND (extra_inputs IS NULL OR NOT extra_inputs::text LIKE '%"code":"recipients"%');

UPDATE dynamic_operation
SET effects = (
        SELECT jsonb_agg(
            CASE
                WHEN effect ->> 'rule' = 'append_list_item'
                 AND effect ->> 'kind' = 'submit_report'
                 AND NOT (coalesce(effect -> 'rawFields', '[]'::jsonb) ? 'recipients')
                THEN jsonb_set(
                    effect,
                    '{rawFields}',
                    coalesce(effect -> 'rawFields', '[]'::jsonb) || '["recipients"]'::jsonb
                )
                ELSE effect
            END
        )
        FROM jsonb_array_elements(effects) effect
    ),
    updater = 'V482',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND operation_code = 'submit_report';
