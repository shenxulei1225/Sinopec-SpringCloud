-- 人员配置页只列出指挥图席位上写了部门名称的部门。
-- 公共卫生、公共文化、网络预案把机关部门写成「机关各部门 / 各职能部门 / 公司职能部门」，页面上就只剩单独点名的质量安全环保部，或一格都没有。
-- 车辆交通、群体性、生产安全里，组员席位已经写了部门，但部门名称是空的，页面同样不显示。
-- 自然灾害的部门框已经画在牵头部门下，框上没有席位，页面不显示。
-- 这里按各预案指挥机构里已经出现的部门补部门名称。机关各部门按这份预案自己的十一家机关部门补，不把管道工程部写进公共卫生这类预案。
-- 部门负责人的职务统一写成「部门名+经理」，这样事件指挥图能对上人员配置里的经理。

CREATE OR REPLACE FUNCTION dynamicbusiness.v404_fill_plan_departments(p_plan bigint, p_template jsonb)
RETURNS jsonb
LANGUAGE plpgsql
AS $$
DECLARE
    v_levels jsonb := '[]'::jsonb;
    v_level jsonb;
    v_groups jsonb;
    v_group jsonb;
    v_seats jsonb;
    v_seat jsonb;
    v_new_groups jsonb;
    v_new_seats jsonb;
    v_post text;
    v_alias text;
    v_canon text;
    v_rest text;
    v_named text[] := ARRAY[]::text[];
    v_dept text;
    v_target int;
    v_i int;
    v_j int;
    v_offices text[] := ARRAY[
        '办公室（党委办公室）',
        '党委组织与宣传部（人力资源部、群众工作部）',
        '战略执行部',
        '财务部',
        '工程管理部',
        '工程技术部',
        '质量安全环保部',
        '物资采办部',
        '公共关系部',
        '纪委办公室（综合监督部）',
        '工程造价管理中心'
    ];
    v_boxes text[] := v_offices || ARRAY['管道工程部', 'LNG工程部', '组织党群部'];
BEGIN
    IF p_template IS NULL OR jsonb_typeof(p_template->'levels') <> 'array' THEN
        RETURN p_template;
    END IF;
    FOR v_level IN SELECT value FROM jsonb_array_elements(p_template->'levels')
    LOOP
        v_groups := COALESCE(v_level->'groups', '[]'::jsonb);
        v_new_groups := '[]'::jsonb;
        v_named := ARRAY[]::text[];
        v_target := NULL;
        FOR v_i IN 0..COALESCE(jsonb_array_length(v_groups), 0) - 1 LOOP
            v_group := v_groups->v_i;
            v_seats := COALESCE(v_group->'seats', '[]'::jsonb);
            v_new_seats := '[]'::jsonb;
            FOR v_j IN 0..COALESCE(jsonb_array_length(v_seats), 0) - 1 LOOP
                v_seat := v_seats->v_j;
                v_post := COALESCE(v_seat->>'postName', '');
                v_alias := NULL;
                v_canon := NULL;
                v_rest := NULL;
                SELECT a.alias, a.canon INTO v_alias, v_canon
                FROM (VALUES
                    ('党委组织与宣传部（人力资源部、群众工作部）', '党委组织与宣传部（人力资源部、群众工作部）'),
                    ('党委组织与宣传部（人力资源部、群众工作部)', '党委组织与宣传部（人力资源部、群众工作部）'),
                    ('纪委办公室（综合监督部）', '纪委办公室（综合监督部）'),
                    ('办公室（党委办公室）', '办公室（党委办公室）'),
                    ('工程造价管理中心', '工程造价管理中心'),
                    ('工程管理部门', '工程管理部'),
                    ('工程管理部', '工程管理部'),
                    ('质量安全环保部', '质量安全环保部'),
                    ('战略执行部', '战略执行部'),
                    ('工程技术部', '工程技术部'),
                    ('物资采办部', '物资采办部'),
                    ('公共关系部', '公共关系部'),
                    ('管道工程部', '管道工程部'),
                    ('LNG工程部', 'LNG工程部'),
                    ('组织党群部', '组织党群部'),
                    ('财务部', '财务部'),
                    ('办公室', '办公室（党委办公室）')
                ) AS a(alias, canon)
                WHERE v_post LIKE a.alias || '%' OR v_post LIKE '公司' || a.alias || '%'
                ORDER BY length(a.alias) DESC
                LIMIT 1;
                IF v_canon IS NOT NULL THEN
                    IF left(v_post, length('公司' || v_alias)) = '公司' || v_alias THEN
                        v_rest := substring(v_post FROM length('公司' || v_alias) + 1);
                    ELSE
                        v_rest := substring(v_post FROM length(v_alias) + 1);
                    END IF;
                    IF v_rest IN ('经理', '主任', '负责人', '主要负责人') THEN
                        v_seat := jsonb_set(v_seat, '{departmentName}', to_jsonb(v_canon), true);
                        v_seat := jsonb_set(v_seat, '{postName}', to_jsonb(v_canon || '经理'), true);
                        v_seat := jsonb_set(v_seat, '{dutyCode}', to_jsonb('manager'::text), true);
                    ELSIF v_rest = '副经理' THEN
                        v_seat := jsonb_set(v_seat, '{departmentName}', to_jsonb(v_canon), true);
                        v_seat := jsonb_set(v_seat, '{postName}', to_jsonb(v_canon || '副经理'), true);
                        v_seat := jsonb_set(v_seat, '{dutyCode}', to_jsonb('deputy'::text), true);
                    ELSIF v_rest IN ('副主任', '分管领导', '业务联系人') THEN
                        v_seat := jsonb_set(v_seat, '{departmentName}', to_jsonb(v_canon), true);
                    END IF;
                END IF;
                IF COALESCE(v_seat->>'departmentName', '') <> '' AND NOT (v_seat->>'departmentName' = ANY(v_named)) THEN
                    v_named := v_named || (v_seat->>'departmentName');
                END IF;
                IF v_post IN ('机关各部门负责人', '各职能部门相关业务负责人', '公司职能部门负责人') THEN
                    v_target := v_i;
                END IF;
                v_new_seats := v_new_seats || jsonb_build_array(v_seat);
            END LOOP;
            -- 框上已经有部门名称的，不再加一格。生产安全的组织党群部框名是全称，席位上写的是组织党群部。
            IF v_group->>'name' = ANY(v_boxes)
               AND NOT EXISTS (
                   SELECT 1 FROM jsonb_array_elements(v_new_seats) s
                   WHERE COALESCE(s->>'departmentName', '') <> ''
               ) THEN
                v_new_seats := v_new_seats || jsonb_build_array(jsonb_build_object(
                    'role', '负责人',
                    'postName', (v_group->>'name') || '经理',
                    'dutyCode', 'manager',
                    'departmentName', v_group->>'name'
                ));
                IF NOT (v_group->>'name' = ANY(v_named)) THEN
                    v_named := v_named || (v_group->>'name');
                END IF;
            END IF;
            v_group := jsonb_set(v_group, '{seats}', v_new_seats, true);
            v_new_groups := v_new_groups || jsonb_build_array(v_group);
        END LOOP;
        IF p_plan IN (10, 11, 13) AND v_target IS NOT NULL THEN
            v_group := v_new_groups->v_target;
            v_seats := COALESCE(v_group->'seats', '[]'::jsonb);
            FOREACH v_dept IN ARRAY v_offices LOOP
                IF NOT (v_dept = ANY(v_named)) THEN
                    v_seats := v_seats || jsonb_build_array(jsonb_build_object(
                        'role', '成员',
                        'postName', v_dept || '经理',
                        'dutyCode', 'manager',
                        'departmentName', v_dept
                    ));
                    v_named := v_named || v_dept;
                END IF;
            END LOOP;
            v_group := jsonb_set(v_group, '{seats}', v_seats, true);
            v_new_groups := jsonb_set(v_new_groups, ARRAY[v_target::text], v_group, true);
        END IF;
        v_level := jsonb_set(v_level, '{groups}', v_new_groups, true);
        v_levels := v_levels || jsonb_build_array(v_level);
    END LOOP;
    RETURN jsonb_set(p_template, '{levels}', v_levels, true);
END;
$$;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1
SET custom_fields = jsonb_set(
        custom_fields,
        '{command_org_template}',
        dynamicbusiness.v404_fill_plan_departments(id, custom_fields->'command_org_template'),
        true
    ),
    updater = 'V404',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND id BETWEEN 10 AND 16
  AND custom_fields ? 'command_org_template';

DROP FUNCTION dynamicbusiness.v404_fill_plan_departments(bigint, jsonb);
