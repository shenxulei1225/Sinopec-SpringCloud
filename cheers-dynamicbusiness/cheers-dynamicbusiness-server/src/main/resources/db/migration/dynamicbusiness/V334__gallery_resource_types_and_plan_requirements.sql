-- 智慧管廊（租户 123）站内应急资源：按各份预案原文的器材清单建资源类型，器材归类，预案写上资源要求。
-- 口径见 docs/动态业务/应急指挥/应急指挥（权威）.md「资源类型」「资源要求」。
-- 1. 资源类型两层，照智慧巡检：车辆和大型装备（救援指挥车、设备运输车辆、柴油发电机、潜水泵），其余器材归物资装备。
--    下一层每种器材一个分类，名称照型号名称。分类已建过时不重复建。
-- 2. 每件器材按它的型号归到对应的分类（归类，不用分类本身就是一条记录的绑定）。型号也挂到这个分类上。
-- 3. 9 份预案的资源要求照 V271 记下的原文清单：每行器材种类、数量、单位。按件计的数量是份数。
--    防恐预案的警戒带原文写 80 米，照写，不换算成卷。预案已写过资源要求时不覆盖。
-- 只动租户 123。物理表不存在的环境跳过。
SET search_path TO dynamicbusiness;

DO $$
DECLARE
    v_root bigint;
    v_parent bigint;
    v_leaf bigint;
    v_group record;
    v_model record;
BEGIN
    IF to_regclass('dynamicbusiness.ent_emergency_resource_t123') IS NULL
       OR to_regclass('dynamicbusiness.dynamic_entity_category_relation_t123') IS NULL THEN
        RETURN;
    END IF;
    SELECT id INTO v_root FROM dynamicbusiness.dynamic_category
    WHERE tenant_id = 123 AND deleted = false AND category_type_code = 'emergency_resource'
      AND code = 'emergency_resource_root';
    IF v_root IS NULL THEN
        RAISE EXCEPTION '智慧管廊站内应急资源没有分类根';
    END IF;

    FOR v_group IN
        SELECT * FROM (VALUES
            ('er-supply', '物资装备', 1, false),
            ('er-vehicle', '车辆和大型装备', 2, true)
        ) AS g(code, name, sort, vehicle)
    LOOP
        SELECT id INTO v_parent FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = 123 AND deleted = false AND category_type_code = 'emergency_resource'
          AND code = v_group.code;
        IF v_parent IS NULL THEN
            INSERT INTO dynamicbusiness.dynamic_category (
                parent_id, name, code, category_type_code, level, sort, status,
                creator, updater, tenant_id, parent_code)
            VALUES (v_root, v_group.name, v_group.code, 'emergency_resource', 2, v_group.sort, 1,
                    'V334', 'V334', 123, 'emergency_resource_root')
            RETURNING id INTO v_parent;
            UPDATE dynamicbusiness.dynamic_category
            SET tree_path = '/' || v_root || '/' || v_parent || '/'
            WHERE id = v_parent;
        END IF;

        FOR v_model IN
            SELECT m.id, m.code, m.name
            FROM dynamicbusiness.dynamic_model m
            WHERE m.tenant_id = 123 AND m.deleted = false AND m.entity_type_code = 'emergency_resource'
              AND m.code LIKE 'er-type-%'
              AND (m.code IN ('er-type-07', 'er-type-10', 'er-type-17', 'er-type-22')) = v_group.vehicle
            ORDER BY m.code
        LOOP
            SELECT id INTO v_leaf FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = 123 AND deleted = false AND category_type_code = 'emergency_resource'
              AND code = 'er-kind-' || v_model.code;
            IF v_leaf IS NULL THEN
                INSERT INTO dynamicbusiness.dynamic_category (
                    parent_id, name, code, category_type_code, level, sort, status,
                    creator, updater, tenant_id, parent_code)
                VALUES (v_parent, v_model.name, 'er-kind-' || v_model.code, 'emergency_resource', 3,
                        substring(v_model.code from 9)::int, 1, 'V334', 'V334', 123, v_group.code)
                RETURNING id INTO v_leaf;
                UPDATE dynamicbusiness.dynamic_category
                SET tree_path = '/' || v_root || '/' || v_parent || '/' || v_leaf || '/'
                WHERE id = v_leaf;
            END IF;

            INSERT INTO dynamicbusiness.dynamic_entity_category_relation_t123 (
                entity_id, category_id, entity_type_code, sort, creator, updater, tenant_id, domain)
            SELECT e.id, v_leaf, 'emergency_resource', 0, 'V334', 'V334', 123, e.domain
            FROM dynamicbusiness.ent_emergency_resource_t123 e
            WHERE e.deleted = false AND e.model_id = v_model.id
              AND NOT EXISTS (
                  SELECT 1 FROM dynamicbusiness.dynamic_entity_category_relation_t123 r
                  WHERE r.tenant_id = 123 AND r.entity_type_code = 'emergency_resource'
                    AND r.entity_id = e.id AND r.category_id = v_leaf);

            INSERT INTO dynamicbusiness.dynamic_model_category_relation (
                model_id, category_id, entity_type_code, sort, creator, updater, tenant_id, model_code, category_code)
            SELECT v_model.id, v_leaf, 'emergency_resource', 0, 'V334', 'V334', 123, v_model.code, 'er-kind-' || v_model.code
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation r
                WHERE r.deleted = false AND r.model_id = v_model.id AND r.category_id = v_leaf);
            IF to_regclass('dynamicbusiness.dynamic_model_category_relation_t123') IS NOT NULL THEN
                INSERT INTO dynamicbusiness.dynamic_model_category_relation_t123 (
                    model_id, category_id, entity_type_code, sort, creator, updater, tenant_id, model_code, category_code)
                SELECT v_model.id, v_leaf, 'emergency_resource', 0, 'V334', 'V334', 123, v_model.code, 'er-kind-' || v_model.code
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation_t123 r
                    WHERE r.deleted = false AND r.model_id = v_model.id AND r.category_id = v_leaf);
            END IF;
        END LOOP;
    END LOOP;

    IF to_regclass('dynamicbusiness.ent_emergentcy_plan_t123') IS NULL THEN
        RETURN;
    END IF;
    CREATE TEMP TABLE v334_need (plan_name text, sort int, model_code text, quantity numeric, unit text) ON COMMIT DROP;
    INSERT INTO v334_need VALUES
('火灾事故应急预案', 1, 'er-type-01', 10, '个'),
('火灾事故应急预案', 2, 'er-type-02', 2, '套'),
('火灾事故应急预案', 3, 'er-type-03', 12, '双'),
('火灾事故应急预案', 4, 'er-type-04', 2, '个'),
('火灾事故应急预案', 5, 'er-type-05', 10, '个'),
('火灾事故应急预案', 6, 'er-type-06', 18, '个'),
('火灾事故应急预案', 7, 'er-type-07', 1, '辆'),
('火灾事故应急预案', 8, 'er-type-08', 10, '部'),
('火灾事故应急预案', 9, 'er-type-09', 1, '具'),
('火灾事故应急预案', 10, 'er-type-10', 1, '台'),
('火灾事故应急预案', 11, 'er-type-11', 1, '个'),
('火灾事故应急预案', 12, 'er-type-12', 15, '卷'),
('火灾事故应急预案', 13, 'er-type-13', 10, '个'),
('火灾事故应急预案', 14, 'er-type-14', 1, '台'),
('有限空间中毒窒息应急预案', 1, 'er-type-01', 10, '个'),
('有限空间中毒窒息应急预案', 2, 'er-type-02', 2, '套'),
('有限空间中毒窒息应急预案', 3, 'er-type-03', 12, '双'),
('有限空间中毒窒息应急预案', 4, 'er-type-04', 2, '个'),
('有限空间中毒窒息应急预案', 5, 'er-type-05', 10, '个'),
('有限空间中毒窒息应急预案', 6, 'er-type-06', 10, '把'),
('有限空间中毒窒息应急预案', 7, 'er-type-07', 1, '辆'),
('有限空间中毒窒息应急预案', 8, 'er-type-08', 10, '部'),
('有限空间中毒窒息应急预案', 9, 'er-type-09', 1, '具'),
('有限空间中毒窒息应急预案', 10, 'er-type-10', 1, '台'),
('有限空间中毒窒息应急预案', 11, 'er-type-11', 1, '个'),
('有限空间中毒窒息应急预案', 12, 'er-type-12', 15, '卷'),
('有限空间中毒窒息应急预案', 13, 'er-type-13', 10, '个'),
('有限空间中毒窒息应急预案', 14, 'er-type-14', 1, '台'),
('有限空间中毒窒息应急预案', 15, 'er-type-15', 1, '条'),
('有限空间中毒窒息应急预案', 16, 'er-type-16', 2, '个'),
('防汛防暴雨应急预案', 1, 'er-type-17', 2, '台'),
('防汛防暴雨应急预案', 2, 'er-type-10', 1, '台'),
('防汛防暴雨应急预案', 3, 'er-type-18', 21, '套'),
('防汛防暴雨应急预案', 4, 'er-type-19', 200, '只'),
('防汛防暴雨应急预案', 5, 'er-type-20', 10, '个'),
('防汛防暴雨应急预案', 6, 'er-type-06', 10, '把'),
('防汛防暴雨应急预案', 7, 'er-type-21', 10, '部'),
('防汛防暴雨应急预案', 8, 'er-type-09', 1, '具'),
('防汛防暴雨应急预案', 9, 'er-type-22', 1, '辆'),
('防汛防暴雨应急预案', 10, 'er-type-11', 1, '个'),
('防汛防暴雨应急预案', 11, 'er-type-12', 15, '卷'),
('防汛防暴雨应急预案', 12, 'er-type-13', 10, '个'),
('防汛防暴雨应急预案', 13, 'er-type-14', 1, '台'),
('防汛防暴雨应急预案', 14, 'er-type-23', 2, '件'),
('防汛防暴雨应急预案', 15, 'er-type-24', 12, '双'),
('防汛防暴雨应急预案', 16, 'er-type-25', 2, '个'),
('防恐应急预案', 1, 'er-type-07', 1, '辆'),
('防恐应急预案', 2, 'er-type-08', 10, '部'),
('防恐应急预案', 3, 'er-type-26', 10, '个'),
('防恐应急预案', 4, 'er-type-11', 3, '个'),
('防恐应急预案', 5, 'er-type-12', 80, '米'),
('防恐应急预案', 6, 'er-type-13', 10, '个'),
('爆管应急预案', 1, 'er-type-17', 2, '台'),
('爆管应急预案', 2, 'er-type-10', 1, '台'),
('爆管应急预案', 3, 'er-type-27', 21, '套'),
('爆管应急预案', 4, 'er-type-19', 200, '只'),
('爆管应急预案', 5, 'er-type-20', 10, '个'),
('爆管应急预案', 6, 'er-type-06', 18, '把'),
('爆管应急预案', 7, 'er-type-07', 1, '辆'),
('爆管应急预案', 8, 'er-type-21', 10, '部'),
('爆管应急预案', 9, 'er-type-09', 1, '具'),
('爆管应急预案', 10, 'er-type-22', 1, '辆'),
('爆管应急预案', 11, 'er-type-11', 1, '个'),
('爆管应急预案', 12, 'er-type-12', 15, '卷'),
('爆管应急预案', 13, 'er-type-13', 10, '个'),
('爆管应急预案', 14, 'er-type-14', 1, '台'),
('爆管应急预案', 15, 'er-type-23', 2, '件'),
('交通事故应急预案', 1, 'er-type-07', 1, '辆'),
('交通事故应急预案', 2, 'er-type-21', 10, '部'),
('交通事故应急预案', 3, 'er-type-28', 2, '个'),
('交通事故应急预案', 4, 'er-type-11', 1, '个'),
('交通事故应急预案', 5, 'er-type-12', 15, '卷'),
('交通事故应急预案', 6, 'er-type-13', 10, '个'),
('交通事故应急预案', 7, 'er-type-29', 10, '个'),
('交通事故应急预案', 8, 'er-type-09', 1, '具'),
('交通事故应急预案', 9, 'er-type-30', 2, '双'),
('交通事故应急预案', 10, 'er-type-31', 10, '双'),
('交通事故应急预案', 11, 'er-type-32', 2, '个'),
('交通事故应急预案', 12, 'er-type-15', 1, '个'),
('交通事故应急预案', 13, 'er-type-33', 10, '个'),
('触电事故应急预案', 1, 'er-type-07', 1, '辆'),
('触电事故应急预案', 2, 'er-type-21', 10, '部'),
('触电事故应急预案', 3, 'er-type-28', 2, '个'),
('触电事故应急预案', 4, 'er-type-11', 1, '个'),
('触电事故应急预案', 5, 'er-type-12', 15, '卷'),
('触电事故应急预案', 6, 'er-type-13', 10, '个'),
('触电事故应急预案', 7, 'er-type-29', 10, '个'),
('触电事故应急预案', 8, 'er-type-09', 1, '具'),
('触电事故应急预案', 9, 'er-type-30', 2, '双'),
('触电事故应急预案', 10, 'er-type-31', 10, '双'),
('触电事故应急预案', 11, 'er-type-32', 2, '个'),
('触电事故应急预案', 12, 'er-type-15', 1, '个'),
('触电事故应急预案', 13, 'er-type-33', 10, '个'),
('防盗应急预案', 1, 'er-type-07', 1, '辆'),
('防盗应急预案', 2, 'er-type-08', 10, '部'),
('防盗应急预案', 3, 'er-type-26', 20, '个'),
('防盗应急预案', 4, 'er-type-11', 1, '个'),
('防盗应急预案', 5, 'er-type-12', 15, '卷'),
('防盗应急预案', 6, 'er-type-13', 10, '个'),
('防盗应急预案', 7, 'er-type-34', 2, '个'),
('防盗应急预案', 8, 'er-type-35', 2, '个'),
('防盗应急预案', 9, 'er-type-36', 2, '个'),
('防盗应急预案', 10, 'er-type-37', 2, '个'),
('防盗应急预案', 11, 'er-type-38', 2, '双'),
('防盗应急预案', 12, 'er-type-39', 2, '个'),
('防盗应急预案', 13, 'er-type-40', 2, '个'),
('防盗应急预案', 14, 'er-type-09', 1, '个'),
('防盗应急预案', 15, 'er-type-15', 1, '条'),
('地震塌方应急预案', 1, 'er-type-17', 2, '台'),
('地震塌方应急预案', 2, 'er-type-10', 1, '台'),
('地震塌方应急预案', 3, 'er-type-27', 21, '套'),
('地震塌方应急预案', 4, 'er-type-19', 200, '只'),
('地震塌方应急预案', 5, 'er-type-20', 10, '个'),
('地震塌方应急预案', 6, 'er-type-06', 18, '把'),
('地震塌方应急预案', 7, 'er-type-07', 1, '辆'),
('地震塌方应急预案', 8, 'er-type-21', 10, '部'),
('地震塌方应急预案', 9, 'er-type-09', 1, '具'),
('地震塌方应急预案', 10, 'er-type-22', 1, '辆'),
('地震塌方应急预案', 11, 'er-type-11', 1, '个'),
('地震塌方应急预案', 12, 'er-type-12', 15, '卷'),
('地震塌方应急预案', 13, 'er-type-13', 10, '个');

    UPDATE dynamicbusiness.ent_emergentcy_plan_t123 p
    SET custom_fields = coalesce(p.custom_fields, '{}'::jsonb) || jsonb_build_object('resource_requirements', req.rows),
        updater = 'V334', update_time = CURRENT_TIMESTAMP
    FROM (
        SELECT n.plan_name,
               jsonb_agg(jsonb_build_object('categoryId', c.id, 'quantity', n.quantity, 'unit', n.unit) ORDER BY n.sort) AS rows
        FROM v334_need n
        JOIN dynamicbusiness.dynamic_category c
          ON c.tenant_id = 123 AND c.deleted = false AND c.category_type_code = 'emergency_resource'
         AND c.code = 'er-kind-' || n.model_code
        GROUP BY n.plan_name
    ) req
    WHERE p.deleted = false AND p.name = req.plan_name
      AND NOT (coalesce(p.custom_fields, '{}'::jsonb) ? 'resource_requirements');
END $$;
