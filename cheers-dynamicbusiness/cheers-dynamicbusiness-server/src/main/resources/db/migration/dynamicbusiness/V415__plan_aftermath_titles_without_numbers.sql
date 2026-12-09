-- 后期处置的小节只留标题。去掉标题前面的编号。
-- 子步骤的句子不动。
UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET aftermath_step_tree_json = (
        SELECT jsonb_agg(
            CASE
                WHEN node ->> 'parentNodeKey' IS NULL THEN
                    jsonb_set(
                        node,
                        '{stepDescription}',
                        to_jsonb(regexp_replace(
                            node ->> 'stepDescription',
                            '^(（[0-9]+）|[0-9]+(\.[0-9]+)*[[:space:]]+)',
                            ''
                        ))
                    )
                ELSE node
            END
            ORDER BY ordinality
        )
        FROM jsonb_array_elements(plan.aftermath_step_tree_json) WITH ORDINALITY AS item(node, ordinality)
    ),
    updater = 'V415',
    update_time = CURRENT_TIMESTAMP
WHERE plan.deleted = false
  AND plan.id BETWEEN 10 AND 16
  AND plan.aftermath_step_tree_json IS NOT NULL;
