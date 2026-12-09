-- 专家库按预案附件补齐，并改用附件上的「技术职称」「专业领域」。
-- 网络预案原先只写入了「职务」这一列的格子，字段名改为技术职称，格子里的原文保留。
-- 公共卫生、生产安全、自然灾害各按自己的专家表写入，并指向已经发布的那一版预案。
-- 车辆交通、公共文化、群体性的附件没有专家表，不建空名单。
-- 仍只写到集团和省公司。同一份预案各公司先用同一批人，以后可在这一条上改。
-- 同一份预案里可以有相同手机号，按姓名和序号区分，不再用手机号当唯一键。

SET search_path TO dynamicbusiness;

UPDATE dynamic_field
SET name = CASE code
        WHEN 'expert_post' THEN '专业领域'
        WHEN 'expert_title' THEN '技术职称'
        WHEN 'employer_name' THEN '现或原工作单位'
        ELSE name
    END,
    description = CASE code
        WHEN 'expert_post' THEN '专业领域'
        WHEN 'expert_title' THEN '技术职称'
        WHEN 'employer_name' THEN '现或原工作单位'
        ELSE description
    END,
    updater = 'V405',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND code IN ('expert_post', 'expert_title', 'employer_name');

UPDATE dynamic_entity_type_base_field
SET field_name = CASE field_code
        WHEN 'expert_post' THEN '专业领域'
        WHEN 'expert_title' THEN '技术职称'
        WHEN 'employer_name' THEN '现或原工作单位'
        WHEN 'mobile' THEN '联系电话'
        ELSE field_name
    END,
    description = CASE field_code
        WHEN 'expert_post' THEN '专业领域'
        WHEN 'expert_title' THEN '技术职称'
        WHEN 'employer_name' THEN '现或原工作单位'
        WHEN 'mobile' THEN '联系电话'
        ELSE description
    END,
    updater = 'V405',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND entity_type_code = 'emergency_expert'
  AND field_code IN ('expert_post', 'expert_title', 'employer_name', 'mobile');

DO $$
DECLARE
    rec record;
    v_table text;
    v_org_table text;
    v_plan_table text;
    v_plan_id bigint;
    v_root bigint;
    v_plan_cat bigint;
    v_model_id bigint;
    spec record;
BEGIN
    CREATE TEMP TABLE v405_experts (
        plan_name text,
        category_code text,
        category_name text,
        sort_no integer,
        expert_post text,
        person_name text,
        expert_title text,
        employer_name text,
        mobile text
    ) ON COMMIT DROP;

    INSERT INTO v405_experts (
        plan_name, category_code, category_name, sort_no,
        expert_post, person_name, expert_title, employer_name, mobile
    ) VALUES
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 1, '病原生物学', '徐建国', '院士', '中国疾控中心', '13910682830'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 2, '流行病学', '曾光', '首席科学家', '中国疾控中心', '18811125660'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 3, '流行病学', '阚飙', '所长/研究员', '中国疾控中心传染病所', '13701243102'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 4, '病毒学', '谭文杰', '研究员', '中国疾控中心病毒病所', '13901037948'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 5, '病毒病学(黄热、登革热、埃博拉等出血热)', '李建东', '研究员', '中国疾控中心病毒病所', '13911211581'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 6, '风险评估', '涂文校', '副研究员', '中国疾控中心应急办', '13521572112'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 7, '细菌学(鼠疫)', '杨瑞馥', '研究员', '军事医学研究院', '13801034560'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 8, '临床医学', '蒋荣猛', '主任医师', '地坛医院', '13911900791'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 9, '卫生检疫', '刘丽娟', '研究员', '中国检验检疫科学研究院', '13671170113'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 10, '职业卫生、公共卫生', '叶宏', '副教授', '中国石油安全环保技术研究院有限公司', '13466738204'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 11, '职业卫生', '宋素合', '高级工程师', '中国石油安全环保技术研究院有限公司', '13683253275'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 12, '职业卫生、流行病学、职业病风险评估', '许文博', '高级工程师', '中国石油安全环保技术研究院有限公司', '13801218655'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 13, '职业卫生、公共卫生', '西晓静', '高级工程师', '中国石油安全环保技术研究院有限公司', '13520056605'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 14, '职业卫生、临床医学', '李冬梅', '副主任医师', '中国石油职业卫生技术研究院有限公司', '15901086311'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 15, '技术负责人、职业卫生、野外海外项目健康管理', '王丹', '评价部主任', '中国石油职业卫生技术服务中心', '18831680423'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 16, '传染病预防、野外海外项目管理', '梁戈清', '副院长/中心常务主任/主任医师', '中国石油集团石油职业卫生技术服务中心河北中石油中心医院', '13903165985'),
        ('公共卫生突发事件专项应急预案', 'expert-plan-public-health', '公共卫生应急专家库', 17, '公共卫生', '曹冰', '高级工程师', '北方管道公司', '18031636163'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 1, '应急管理', '曹广明', '教高', '中石化能环部', '13910975167'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 2, '应急管理', '赵德贵', '教高', '原中国石油天然气与管道分公司', '13910210261'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 3, '应急管理', '苗震', '科长', '长庆油田公司苏南作业区', '13772102163'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 4, '应急管理', '熊勇', '科长', '西南油气田公司净化总厂', '13609405253'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 5, '安全管理', '孙俊亭', '安全副总监', '对外合作经理部', '13601256612'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 6, '安全管理', '牛四胜', '高工', '长庆油田', NULL),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 7, '消防', '牟永春', '室主任', '规划总院油气田所', '18500362135'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 8, '消防', '王忠祥', '高工', '规划总院油气田所', '18500362173'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 9, '消防', '张佃敏', '室主任', '规划总院油气田所', '18500362171'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 10, '设备', '常万成', '科长', '大庆油田特种设备检验中心', '13936965381'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 11, '特种设备', '单洪祥', '总工程师', '大庆油田特种设备检验中心', '13936900777'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 12, '设备检测', '万建庆', '科长', '大庆油田特种设备检验中心', '13069612119'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 13, '设备', '张伟', '科长', '大庆油田特种设备检验中心', '13114596099'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 14, '设备管理', '熊中琼', '科长', '西南油气田公司储气库管理处', '13983594156'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 15, '设备监督', '马宏才', '高工', '长庆油田分公司安全环保监督部', '18609512186'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 16, '自控', '王晓军', '副科长', '长庆油田分公司安全环保监督中心', '15191984131'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 17, '自控', '藏卫国', '科长', '大港油田公司HSE监督总站', '13132161885'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 18, '自控', '胡滨涛', '科长', '西南油气田公司储气库管理处', '18315134889'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 19, '地下水', '魏健', '副研究员', '中国环科院', '13811993368'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 20, '静电检测', '何明俊', '副院长', '安全环保技术研究院大连分院', '13609846189'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 21, '防雷防静电', '娄仁杰', '副总工程师', '安全环保技术研究院大连分院', '13050519399'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 22, '防雷防静电', '于海波', '室主任', '安全环保技术研究院大连分院', '13610960138'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 23, '电气', '向阳', '副科长', '长庆油田公司安全环保监督中心', '15049884573'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 24, '电气', '陈浩', '科长', '西南油气田公司储气库管理处', '13677678887'),
        ('生产安全事故综合应急预案', 'expert-plan-production-safety', '生产安全应急专家库', 25, '电气', '李颜', '科长', '大港油田公司HSE监督总站', '13802173060'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 1, '应急管理', '曹广明', '教高', '中石化能环部', '13910975167'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 2, '应急管理', '赵德贵', '教高', '原中国石油天然气与管道分公司', '13910210261'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 3, '应急管理', '苗震', '科长', '长庆油田公司苏南作业区', '13772102163'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 4, '应急管理', '熊勇', '科长', '西南油气田公司净化总厂', '13609405253'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 5, '安全管理', '孙俊亭', '安全副总监', '对外合作经理部', '13601256612'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 6, '安全管理', '牛四胜', '高工', '长庆油田', '13830465918'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 7, '勘探', '崔元顺', '教高', '中石化新星公司', '13261060786'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 8, '压裂工程', '荣光迪', '高工', '吉林油田公司', '15981412799'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 9, '钻井、安全', '张明义', '高工', '冀东油田', '13903150391'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 10, '采油、钻井、井下作业、修井', '王家齐', '高工', '大庆井下作业公司、工程地质研究所', '13188956722'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 11, '采油、钻井、井下作业', '张育勤', '高工', '中国认证认可协会', '13069602929'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 12, '地下水', '张国', '高工', '中国环科院', '13701298316'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 13, '地下水', '魏健', '副研究员', '中国环科院', '13811993368'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 14, '防雷防静电', '娄仁杰', '副总工程师', '安全环保技术研究院大连分院', '13050519399'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 15, '防雷防静电', '于海波', '室主任', '安全环保技术研究院大连分院', '13610960138'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 16, '政策法规', '杜德林', '高工', '勘探开发研究院', '13601377342'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 17, '政策法规', '梁林佐', '高工', '中石油安全环保院', '13910824346'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 18, '政策法规', '丁毅', '副处长', '中石油安全环保院', '13910413239'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 19, '油气储运', '杨洪兵', '高工', '西气东输公司', '15821665605'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 20, '油气储运', '殷晓波', '高工', '东部储运公司', '13952267803、18552920720'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 21, '油气储运', '兰才富', '高工', '西南管道公司', '18180607968'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 22, '油气储运', '贾永华', '高工', '西部管道公司', '13609981032'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 23, '油气储运', '郑登锋', '高工', '西部管道公司', '13999209172'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 24, '油气储运', '刘欣', '高工', 'CPE华北分公司', '15031790168'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 25, '天然气处理', '王平安', '副科长', '长庆油田公司安全环保监督中心', '13891203708'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 26, '炼油、储运、管道工程', '范慎荣', '高工', '北京中油安全环境认证中心', '13716255728'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 27, '水环境', '陈进富', '教授', '中国石油大学（北京）', '13501064489'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 28, '大气环境', '向启贵', '高工', '西南油气田分公司安全环保与技术监督研究院', '13980981681'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 29, '土壤环境', '王占生', '高工', '中国石油安全环保技术研究院', '13581832771'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 30, '海洋环境', '马廷雷', '高工', '中国石油海洋工程有限公司', '13311139510'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 31, '环境监测', '李巨峰', '高工', '中国石油集团环境监测总站', '13911968736'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 32, '特殊风险', '刘石', '高工', '中国石油川庆钻探工程公司', '13981819195'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 33, '生态保护', '李兴春', '高工', '中国石油安全环保技术研究院', '13910012067'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 34, '环境法规标准', '梁林佐', '高工', '中国石油安全环保技术研究院', '13910824346'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 35, '环境损害评估', '于景琦', '高工', '中国石油集团公司环境工程评估中心', '13311156331'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 36, '环境风险管理', '丁毅', '高工', '中国石油安全环保技术研究院', '13910824346'),
        ('自然灾害突发事件专项应急预案', 'expert-plan-natural-disaster', '自然灾害应急专家库', 37, '环境影响评价', '王彦昌', '高工', '中国石油安全环保技术研究院', '13321187506');

    FOR rec IN
        SELECT DISTINCT tenant_id
        FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'emergency_expert'
    LOOP
        v_table := 'ent_emergency_expert_t' || rec.tenant_id::text;
        v_org_table := 'ent_organization_t' || rec.tenant_id::text;
        v_plan_table := 'ent_emergentcy_plan_t' || rec.tenant_id::text;
        EXECUTE format('DROP INDEX IF EXISTS dynamicbusiness.%I', 'uk_' || v_table || '_seat');

        SELECT id INTO v_root FROM dynamicbusiness.dynamic_category
        WHERE tenant_id = rec.tenant_id AND deleted = false AND code = 'emergency_expert_root';
        SELECT id INTO v_model_id FROM dynamicbusiness.dynamic_model
        WHERE tenant_id = rec.tenant_id AND deleted = false AND code = 'MODEL-emergency-expert';
        IF v_root IS NULL OR v_model_id IS NULL THEN
            CONTINUE;
        END IF;

        FOR spec IN
            SELECT DISTINCT plan_name, category_code, category_name
            FROM v405_experts
        LOOP
            EXECUTE format(
                'SELECT id FROM dynamicbusiness.%I WHERE deleted = false AND publish_status = ''PUBLISHED'' AND name = %L ORDER BY version_no DESC LIMIT 1',
                v_plan_table, spec.plan_name)
            INTO v_plan_id;
            IF v_plan_id IS NULL THEN
                CONTINUE;
            END IF;

            SELECT id INTO v_plan_cat FROM dynamicbusiness.dynamic_category
            WHERE tenant_id = rec.tenant_id AND deleted = false AND code = spec.category_code;
            IF v_plan_cat IS NULL THEN
                INSERT INTO dynamicbusiness.dynamic_category (
                    name, code, category_type_code, parent_id, status, level, creator, tenant_id, parent_code
                ) VALUES (
                    spec.category_name, spec.category_code, 'emergency_expert',
                    v_root, 1, 2, 'V405', rec.tenant_id, 'emergency_expert_root'
                ) RETURNING id INTO v_plan_cat;
                UPDATE dynamicbusiness.dynamic_category
                SET tree_path = '/' || v_root::text || '/' || v_plan_cat::text || '/'
                WHERE id = v_plan_cat;
            END IF;

            IF rec.tenant_id = 1 THEN
                INSERT INTO dynamicbusiness.dynamic_model_category_relation_t1 (
                    model_id, category_id, entity_type_code, sort, creator, updater, tenant_id, model_code, category_code
                )
                SELECT v_model_id, v_plan_cat, 'emergency_expert', 0, 'V405', 'V405', rec.tenant_id,
                       'MODEL-emergency-expert', spec.category_code
                WHERE NOT EXISTS (
                    SELECT 1 FROM dynamicbusiness.dynamic_model_category_relation_t1 x
                    WHERE x.tenant_id = rec.tenant_id AND x.deleted = false
                      AND x.model_code = 'MODEL-emergency-expert' AND x.category_code = spec.category_code
                );
            END IF;

            EXECUTE format($ins$
                INSERT INTO dynamicbusiness.%I (
                    tenant_id, entity_type_code, model_id, name, code, parent_id, sort, status,
                    custom_fields, creator, updater, deleted,
                    organization_id, expert_plan_id, expert_post, expert_title, employer_name, mobile
                )
                SELECT %s, 'emergency_expert', %s, e.person_name,
                       'EX-' || o.id::text || '-' || %s::text || '-S' || e.sort_no::text,
                       0, e.sort_no, 1,
                       '{}'::jsonb, 'V405', 'V405', false,
                       o.id, %s, e.expert_post, e.expert_title, e.employer_name, e.mobile
                FROM dynamicbusiness.%I o
                JOIN dynamicbusiness.dynamic_model m ON m.id = o.model_id AND m.deleted = false
                JOIN v405_experts e ON e.plan_name = %L
                WHERE o.deleted = false
                  AND m.name IN ('集团', '省公司')
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.%I own
                      WHERE own.deleted = false AND own.tenant_id = %s
                        AND own.organization_id = o.id AND own.expert_plan_id = %s
                        AND own.name = e.person_name AND own.sort = e.sort_no
                  )
            $ins$, v_table, rec.tenant_id, v_model_id, v_plan_id, v_plan_id, v_org_table, spec.plan_name, v_table, rec.tenant_id, v_plan_id);

            IF rec.tenant_id = 1 THEN
                INSERT INTO dynamicbusiness.dynamic_entity_category_relation_t1 (
                    entity_id, category_id, entity_type_code, sort, creator, updater, tenant_id
                )
                SELECT ent.id, v_plan_cat, 'emergency_expert', ent.sort, 'V405', 'V405', rec.tenant_id
                FROM dynamicbusiness.ent_emergency_expert_t1 ent
                WHERE ent.deleted = false AND ent.expert_plan_id = v_plan_id
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.dynamic_entity_category_relation_t1 x
                      WHERE x.deleted = false AND x.tenant_id = rec.tenant_id
                        AND x.entity_type_code = 'emergency_expert'
                        AND x.entity_id = ent.id AND x.category_id = v_plan_cat
                  );

                INSERT INTO dynamicbusiness.dynamic_model_entity_relation_t1 (
                    model_id, model_entity_type_code, entity_id, entity_type_code, sort, creator, updater, tenant_id
                )
                SELECT v_model_id, 'emergency_expert', ent.id, 'emergency_expert', ent.sort, 'V405', 'V405', rec.tenant_id
                FROM dynamicbusiness.ent_emergency_expert_t1 ent
                WHERE ent.deleted = false AND ent.expert_plan_id = v_plan_id
                  AND NOT EXISTS (
                      SELECT 1 FROM dynamicbusiness.dynamic_model_entity_relation_t1 x
                      WHERE x.deleted = false AND x.tenant_id = rec.tenant_id
                        AND x.model_entity_type_code = 'emergency_expert'
                        AND x.model_id = v_model_id AND x.entity_id = ent.id
                  );
            END IF;
        END LOOP;
    END LOOP;
END $$;
