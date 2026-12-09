-- 生产安全 II 级拆出的第三步，步骤名称是调拨资源。
-- 出入库是点开调拨之后写出库单和装车确认，不作为这一步的名称。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET step_tree_json = jsonb_set(
      plan.step_tree_json,
      '{methods}',
      (
        SELECT jsonb_agg(
                 CASE
                   WHEN method->>'methodKey' = 'II' THEN jsonb_set(
                     method,
                     '{stepTree}',
                     (
                       SELECT jsonb_agg(
                                CASE
                                  WHEN step->>'nodeKey' = 'ii-2-stock'
                                    THEN jsonb_set(step, '{stepDescription}', '"调拨资源"'::jsonb)
                                  ELSE step
                                END
                                ORDER BY step_ord
                              )
                       FROM jsonb_array_elements(method->'stepTree') WITH ORDINALITY AS step_row(step, step_ord)
                     )
                   )
                   ELSE method
                 END
                 ORDER BY method_ord
               )
        FROM jsonb_array_elements(plan.step_tree_json->'methods') WITH ORDINALITY AS method_row(method, method_ord)
      )
    )
WHERE id = 14
  AND deleted = false
  AND EXISTS (
    SELECT 1
    FROM jsonb_array_elements(plan.step_tree_json->'methods') method,
         jsonb_array_elements(method->'stepTree') step
    WHERE step->>'nodeKey' = 'ii-2-stock'
  );
