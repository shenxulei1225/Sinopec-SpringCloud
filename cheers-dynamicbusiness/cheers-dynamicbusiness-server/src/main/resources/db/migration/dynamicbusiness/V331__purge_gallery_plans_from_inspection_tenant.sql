-- 智慧巡检（租户 1）里误录了武汉管廊项目公司的 9 份预案。这 9 份属于智慧管廊（租户 123），智慧管廊那边另有一份。
-- 按这 9 份预案造的 9 起演练事件，以及用错预案的「金桥厂区火灾」，已经在页面上删除（打了删除标记）。
-- 本脚本把这些已作废的行从库里删掉，连同 2026-10-15 这批事件留下的、已作废的响应记录。
-- 只删已作废的行，不动未作废的记录。「金桥厂区火灾」由用户在应急页面重新接报。
-- 物理表不存在的环境直接跳过。
SET search_path TO dynamicbusiness;

DO $$
BEGIN
    IF to_regclass('dynamicbusiness.ent_emergentcy_plan_t1') IS NOT NULL THEN
        DELETE FROM dynamicbusiness.ent_emergentcy_plan_t1
        WHERE tenant_id = 1 AND deleted = true
          AND name IN ('触电事故应急预案', '火灾事故应急预案', '地震塌方应急预案', '交通事故应急预案',
                       '有限空间中毒窒息应急预案', '防汛防暴雨应急预案', '爆管应急预案',
                       '防恐应急预案', '防盗应急预案');
    END IF;

    IF to_regclass('dynamicbusiness.ent_emergency_t1') IS NOT NULL THEN
        DELETE FROM dynamicbusiness.ent_emergency_t1
        WHERE tenant_id = 1 AND deleted = true
          AND name IN ('触电事故演练', '火灾事故演练', '地震塌方演练', '交通事故演练',
                       '有限空间中毒窒息演练', '防汛防暴雨演练', '爆管演练', '防恐演练', '防盗演练',
                       '金桥厂区火灾');
    END IF;

    IF to_regclass('dynamicbusiness.ent_emergency_response_t1') IS NOT NULL THEN
        DELETE FROM dynamicbusiness.ent_emergency_response_t1
        WHERE tenant_id = 1 AND deleted = true
          AND create_time >= TIMESTAMP '2026-10-15 00:00:00'
          AND create_time < TIMESTAMP '2026-10-16 00:00:00';
    END IF;
END $$;
