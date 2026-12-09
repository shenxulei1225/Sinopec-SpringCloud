-- 需要许可的步骤关联许可证类型，只存类型编号。
-- 管道焊接、焊缝无损检测关联动火。吊装就位关联吊装。受限空间作业关联受限空间。

DO $$
DECLARE
    rec record;
    v_table text;
    v_permit_table text;
    v_hot bigint;
    v_lift bigint;
    v_confined bigint;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        v_permit_table := 'ent_permit_type_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NULL
           OR to_regclass('dynamicbusiness.' || v_permit_table) IS NULL THEN
            CONTINUE;
        END IF;

        EXECUTE format(
            'SELECT id FROM dynamicbusiness.%I WHERE deleted = false AND code = $1 ORDER BY id LIMIT 1',
            v_permit_table
        ) INTO v_hot USING 'permit-type-hot-work';
        EXECUTE format(
            'SELECT id FROM dynamicbusiness.%I WHERE deleted = false AND code = $1 ORDER BY id LIMIT 1',
            v_permit_table
        ) INTO v_lift USING 'permit-type-lifting';
        EXECUTE format(
            'SELECT id FROM dynamicbusiness.%I WHERE deleted = false AND code = $1 ORDER BY id LIMIT 1',
            v_permit_table
        ) INTO v_confined USING 'permit-type-confined';

        IF v_hot IS NOT NULL THEN
            EXECUTE format($c$
                UPDATE dynamicbusiness.%I AS work
                SET step_tree_json = (
                    SELECT COALESCE(jsonb_agg(
                        CASE
                            WHEN elem->>'nodeType' = 'GROUP'
                              OR COALESCE(elem->>'permitRequired', 'false') <> 'true'
                            THEN elem
                            ELSE elem || jsonb_build_object(
                                'permitTypeRefs',
                                jsonb_build_array(jsonb_build_object(
                                    'entityTypeCode', 'permit_type', 'id', %s
                                ))
                            )
                        END
                        ORDER BY ord
                    ), '[]'::jsonb)
                    FROM jsonb_array_elements(work.step_tree_json) WITH ORDINALITY AS t(elem, ord)
                ),
                update_time = CURRENT_TIMESTAMP
                WHERE work.deleted = false
                  AND work.code IN ('standard-work-weld', 'standard-work-weld-inspect')
            $c$, v_table, v_hot);
        END IF;

        IF v_lift IS NOT NULL THEN
            EXECUTE format($c$
                UPDATE dynamicbusiness.%I AS work
                SET step_tree_json = (
                    SELECT COALESCE(jsonb_agg(
                        CASE
                            WHEN elem->>'nodeType' = 'GROUP'
                              OR COALESCE(elem->>'permitRequired', 'false') <> 'true'
                            THEN elem
                            ELSE elem || jsonb_build_object(
                                'permitTypeRefs',
                                jsonb_build_array(jsonb_build_object(
                                    'entityTypeCode', 'permit_type', 'id', %s
                                ))
                            )
                        END
                        ORDER BY ord
                    ), '[]'::jsonb)
                    FROM jsonb_array_elements(work.step_tree_json) WITH ORDINALITY AS t(elem, ord)
                ),
                update_time = CURRENT_TIMESTAMP
                WHERE work.deleted = false AND work.code = 'standard-work-lift'
            $c$, v_table, v_lift);
        END IF;

        IF v_confined IS NOT NULL THEN
            EXECUTE format($c$
                UPDATE dynamicbusiness.%I AS work
                SET step_tree_json = (
                    SELECT COALESCE(jsonb_agg(
                        CASE
                            WHEN elem->>'nodeType' = 'GROUP'
                              OR COALESCE(elem->>'permitRequired', 'false') <> 'true'
                            THEN elem
                            ELSE elem || jsonb_build_object(
                                'permitTypeRefs',
                                jsonb_build_array(jsonb_build_object(
                                    'entityTypeCode', 'permit_type', 'id', %s
                                ))
                            )
                        END
                        ORDER BY ord
                    ), '[]'::jsonb)
                    FROM jsonb_array_elements(work.step_tree_json) WITH ORDINALITY AS t(elem, ord)
                ),
                update_time = CURRENT_TIMESTAMP
                WHERE work.deleted = false AND work.code = 'standard-work-confined'
            $c$, v_table, v_confined);
        END IF;
    END LOOP;
END $$;
