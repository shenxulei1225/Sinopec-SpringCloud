-- 外部救援资源是现实中存在的医院、消防、公安等单位，不属于任何场站、管廊设施或管线段。
-- 应急时只按事件位置看它周边有哪些单位，不按归属收窄。
-- 1. 撤掉外部救援资源目录的归属声明。数据权限不再按管线段收窄这本目录，地图页也不再按管线段分级。
-- 2. 型号上不再配「所属管线段」。登记外部单位时不再要求选管线段。
-- 3. 清掉记录上已写的所属场站、所属管廊设施和所属管线段。
-- 物理表不存在的环境跳过第 3 步。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.dynamic_catalog_ownership
SET deleted = true, updater = 'V332', update_time = CURRENT_TIMESTAMP
WHERE deleted = false AND registry_code = 'external_rescue_resource';

UPDATE dynamicbusiness.dynamic_model_field_assignment a
SET deleted = true, updater = 'V332', update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.dynamic_model m
WHERE a.deleted = false AND a.model_id = m.id
  AND m.entity_type_code = 'external_rescue_resource'
  AND a.field_code IN ('pipeline_segment_id', 'facility_id');

DO $$
DECLARE
    v_table text;
BEGIN
    FOREACH v_table IN ARRAY ARRAY['ent_external_rescue_resource_t1', 'ent_external_rescue_resource_t123'] LOOP
        IF to_regclass('dynamicbusiness.' || v_table) IS NOT NULL THEN
            EXECUTE format(
                'UPDATE dynamicbusiness.%I SET facility_id = NULL, pipeline_segment_id = NULL, '
                || 'updater = ''V332'', update_time = CURRENT_TIMESTAMP '
                || 'WHERE facility_id IS NOT NULL OR pipeline_segment_id IS NOT NULL',
                v_table);
        END IF;
    END LOOP;
END $$;
