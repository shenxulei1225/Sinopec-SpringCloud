-- 标准作业抬头增加「申请要交的材料」。
-- 材料只写名称、是否必交和说明。交上来的文件不写回这一条规程。
-- 已有规程按作业名称补清单。名称对不上时按大类补。打开页面不补。
SET search_path TO dynamicbusiness;

INSERT INTO dynamic_field (
    code, name, type, source, status, options, provider_code, semantic_type,
    creator, create_time, updater, update_time, deleted, tenant_id, governance_status)
SELECT
    'apply_materials', '申请要交的材料', 'JSON', 'SYSTEM', 1, NULL, NULL, NULL,
    'flyway-v451', CURRENT_TIMESTAMP, 'flyway-v451', CURRENT_TIMESTAMP, false, tenants.tenant_id, 'COMPANY'
FROM (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'standard_work'
) tenants
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_field f
    WHERE f.deleted = false AND f.tenant_id = tenants.tenant_id AND f.code = 'apply_materials'
);

INSERT INTO dynamic_entity_type_base_field (
    entity_type_code, field_code, field_name, data_type, required, sort_order,
    status, library_field_id, creator, create_time, updater, update_time, deleted, tenant_id,
    is_searchable, is_filterable, is_sortable, description)
SELECT
    'standard_work', 'apply_materials', '申请要交的材料', 'JSON', false, 3,
    1, f.id, 'flyway-v451', CURRENT_TIMESTAMP, 'flyway-v451', CURRENT_TIMESTAMP, false, tenants.tenant_id,
    false, false, false, '名称、是否必交、说明。文件写在这一次申请上'
FROM (
    SELECT DISTINCT tenant_id FROM dynamic_entity_type
    WHERE deleted = false AND code = 'standard_work'
) tenants
JOIN dynamic_field f
  ON f.deleted = false AND f.tenant_id = tenants.tenant_id AND f.code = 'apply_materials'
WHERE NOT EXISTS (
    SELECT 1 FROM dynamic_entity_type_base_field bf
    WHERE bf.deleted = false AND bf.tenant_id = tenants.tenant_id
      AND bf.entity_type_code = 'standard_work' AND bf.field_code = 'apply_materials'
);

INSERT INTO dynamic_model_field_assignment (
    model_id, field_id, model_code, field_code,
    required, is_searchable, is_filterable, is_sortable, sort,
    default_value, target_entity_type, field_source,
    creator, create_time, updater, update_time, deleted, tenant_id)
SELECT
    m.id, f.id, m.code, 'apply_materials',
    false, false, false, false, 3,
    NULL, NULL, 'BASE',
    'flyway-v451', CURRENT_TIMESTAMP, 'flyway-v451', CURRENT_TIMESTAMP, false, m.tenant_id
FROM dynamic_model m
JOIN dynamic_field f
  ON f.deleted = false AND f.tenant_id = m.tenant_id AND f.code = 'apply_materials'
WHERE m.deleted = false AND m.entity_type_code = 'standard_work'
  AND NOT EXISTS (
      SELECT 1 FROM dynamic_model_field_assignment a
      WHERE a.deleted = false AND a.tenant_id = m.tenant_id
        AND a.model_id = m.id AND a.field_code = 'apply_materials'
  );

CREATE OR REPLACE FUNCTION dynamicbusiness.v451_material(p_name text, p_required boolean, p_note text)
RETURNS jsonb
LANGUAGE sql IMMUTABLE AS $$
    SELECT jsonb_build_object('name', p_name, 'required', p_required, 'note', p_note);
$$;

CREATE OR REPLACE FUNCTION dynamicbusiness.v451_apply_materials(p_name text, p_category text)
RETURNS jsonb
LANGUAGE plpgsql IMMUTABLE AS $$
BEGIN
    IF p_name IN ('管道焊接') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('作业方案', true, '写明焊点、时间、人员，以及与规程有没有差别'),
            dynamicbusiness.v451_material('动火点示意图', true, '标出焊点和周围设备'),
            dynamicbusiness.v451_material('焊工证件', true, '施焊人的焊工证'),
            dynamicbusiness.v451_material('隔离和盲板说明', true, '写明隔离开的设备和盲板')
        );
    ELSIF p_name IN ('焊缝无损检测') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('作业方案', true, '写明焊缝、方法和人员'),
            dynamicbusiness.v451_material('焊缝编号图', true, '每条焊缝有编号'),
            dynamicbusiness.v451_material('检测方法说明', true, '写明方法和合格标准'),
            dynamicbusiness.v451_material('动火许可仍有效的说明', true, '检测时对应的动火许可还在有效期内')
        );
    ELSIF p_name IN ('管道应力检测') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('检测方案', true, '写明测点和采集要求'),
            dynamicbusiness.v451_material('测点布置图', true, '标出测点位置'),
            dynamicbusiness.v451_material('仪器检定证明', true, '本次使用的仪器在检定有效期内')
        );
    ELSIF p_name IN ('吊装就位') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('吊装方案', true, '写明方法、步骤、计算、站位、人员和应急'),
            dynamicbusiness.v451_material('起重机和吊索具合格证明', true, '本次使用的起重机和索具'),
            dynamicbusiness.v451_material('指挥证件', true, '起重指挥的证件'),
            dynamicbusiness.v451_material('司索证件', true, '司索人员的证件')
        );
    ELSIF p_name IN ('受限空间作业', '油罐进罐检查', '油罐清罐', '分离器开筒检查') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('作业方案', true, '写明进入点、时间、人员和应急'),
            dynamicbusiness.v451_material('进入点示意图', true, '标出入口和撤离路线'),
            dynamicbusiness.v451_material('隔离清单', true, '写明隔离开的进出口'),
            dynamicbusiness.v451_material('气体检测计划', true, '写明检测气体、位置和时限'),
            dynamicbusiness.v451_material('应急救援措施', true, '写明筒外或罐外如何救援')
        );
    ELSIF p_name IN ('管沟开挖') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('作业方案', true, '写明开挖范围、深度和回填要求'),
            dynamicbusiness.v451_material('作业方案图', true, '用于现场划线和立桩'),
            dynamicbusiness.v451_material('地下隐蔽设施资料', true, '写明已知的地下管线和电缆')
        );
    ELSIF p_name IN ('清管收发') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('清管方案', true, '写明发送、接收和人员'),
            dynamicbusiness.v451_material('开盲板前压力为零的确认', true, '写明如何确认筒内压力为零')
        );
    ELSIF p_name IN ('站场放空') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('放空方案', true, '写明放空量和控制方式'),
            dynamicbusiness.v451_material('警戒范围', true, '写明放空区警戒')
        );
    ELSIF p_name IN ('氮气置换') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('置换方案', true, '写明置换范围和排气口'),
            dynamicbusiness.v451_material('含氧指标', true, '写明允许导入天然气前的含氧量')
        );
    ELSIF p_name IN ('加热炉启停') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('启停方案', true, '写明点火或停炉步骤'),
            dynamicbusiness.v451_material('炉膛吹扫说明', true, '点火前如何吹扫。这次不办动火许可')
        );
    ELSIF p_name IN ('安全截断阀复位') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('截断原因说明', true, '原因不明不得复位'),
            dynamicbusiness.v451_material('调控同意', true, '写明同意复位的调控记录')
        );
    ELSIF p_name IN ('入库检查') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('到货单据', true, '按单据核对数量和包装'),
            dynamicbusiness.v451_material('不合格隔离说明', true, '不合格货物如何单独放开')
        );
    ELSIF p_name IN ('加剂作业') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('作业方案', true, '写明加入位置和人员'),
            dynamicbusiness.v451_material('剂种和加入量', true, '与交底一致，泄漏时停止')
        );
    ELSIF p_name IN ('卸气作业') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('卸气方案', true, '写明接口、人员和泄压'),
            dynamicbusiness.v451_material('无明火和接地说明', true, '写明现场如何禁止明火并接地')
        );
    ELSIF p_name IN ('水路收发油') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('收发油方案', true, '写明船、油品、流程和液位'),
            dynamicbusiness.v451_material('船岸检查说明', true, '先接地后接管，雷雨暂停')
        );
    ELSIF p_name IN ('铁路槽车收发油') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('收发油方案', true, '写明槽车、油品和流程'),
            dynamicbusiness.v451_material('车号和铅封核对', true, '核对车号、品名和铅封')
        );
    ELSIF p_name IN ('撬管机电机检查') THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('检查范围', true, '写明要检查的电机'),
            dynamicbusiness.v451_material('停电挂牌说明', true, '停电、挂牌、接地后再检查')
        );
    ELSIF p_category = '收发油' THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('作业方案', true, '写明罐号或车船、油品、流程和液位控制'),
            dynamicbusiness.v451_material('作业人员名单', true, '写明操作人和监护人'),
            dynamicbusiness.v451_material('接地和流程确认说明', true, '写明接地和流程如何确认')
        );
    ELSIF p_category = '天然气' THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('操作方案', true, '写明调控同意、流程和压力'),
            dynamicbusiness.v451_material('作业人员名单', true, '写明操作人和监护人'),
            dynamicbusiness.v451_material('警戒或停工说明', true, '写明超压、泄漏或压差过大时如何停下')
        );
    ELSIF p_category = '设备检查' THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('检查范围', true, '写明检查哪台设备、不打开哪些盖'),
            dynamicbusiness.v451_material('作业人员名单', true, '写明检查人'),
            dynamicbusiness.v451_material('停工条件说明', true, '写明泄漏、超限或振动时如何停下')
        );
    ELSIF p_category = '检测' THEN
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('检测方案', true, '写明检测对象和方法'),
            dynamicbusiness.v451_material('仪器检定证明', true, '本次使用的仪器在检定有效期内')
        );
    ELSE
        RETURN jsonb_build_array(
            dynamicbusiness.v451_material('作业方案', true, '写明地点、时间、人员，以及与规程有没有差别'),
            dynamicbusiness.v451_material('作业人员名单', true, '写明参加这次作业的人')
        );
    END IF;
END;
$$;

DO $$
DECLARE
    rec record;
    v_table text;
    v_rel text;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        v_table := 'ent_standard_work_t' || rec.tenant_id::text;
        v_rel := 'dynamic_entity_category_relation_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_table) IS NULL THEN
            CONTINUE;
        END IF;
        EXECUTE format('ALTER TABLE dynamicbusiness.%I ADD COLUMN IF NOT EXISTS apply_materials jsonb', v_table);
        IF to_regclass('dynamicbusiness.' || v_rel) IS NULL THEN
            CONTINUE;
        END IF;
        EXECUTE format($c$
            UPDATE dynamicbusiness.%I e
            SET apply_materials = dynamicbusiness.v451_apply_materials(e.name, c.name),
                updater = 'flyway-v451',
                update_time = CURRENT_TIMESTAMP
            FROM dynamicbusiness.%I r
            JOIN dynamicbusiness.dynamic_category c ON c.id = r.category_id AND c.deleted = false
            WHERE r.entity_id = e.id
              AND r.deleted = false
              AND r.entity_type_code = 'standard_work'
              AND e.deleted = false
        $c$, v_table, v_rel);
    END LOOP;
END;
$$;
