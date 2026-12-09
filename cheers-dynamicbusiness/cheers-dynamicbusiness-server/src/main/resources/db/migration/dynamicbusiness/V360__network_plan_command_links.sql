-- 网络及信息系统安全突发事件专项应急预案：按原文图1写下两种连线。
-- 管理流程是实线，从上级指向下级。支持流程是虚线，从技术支持队伍和网络安全专家指向被支持的框。
-- 框的位置仍是：技术支持队伍在职能部门左边，网络安全专家在办公室右边。
-- 席位和职责保持原样。再执行一次不会多出一个专家框，连线也按同样的九条重写。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        plan.custom_fields,
        '{command_org_template,levels}',
        (
            SELECT jsonb_agg(fixed.level ORDER BY fixed.ord)
            FROM (
                SELECT t.ord,
                       jsonb_set(t.lv, '{groups}', patched.groups, true) AS level
                FROM jsonb_array_elements(plan.custom_fields->'command_org_template'->'levels')
                         WITH ORDINALITY AS t(lv, ord)
                CROSS JOIN LATERAL (
                    SELECT COALESCE(jsonb_agg(one.group ORDER BY one.gord), '[]'::jsonb)
                               || CASE
                                      WHEN bool_or(one.group->>'id' LIKE '%-expert') THEN '[]'::jsonb
                                      ELSE jsonb_build_array(jsonb_build_object(
                                              'id', (t.lv->>'level') || '-expert',
                                              'name', '集团公司网络安全专家',
                                              'secondName', '',
                                              'parentId', (t.lv->>'level') || '-office',
                                              'attach', 'row-right',
                                              'line', 'support',
                                              'supportTo', jsonb_build_array(
                                                      (t.lv->>'level') || '-company',
                                                      (t.lv->>'level') || '-depts'),
                                              'duties', '',
                                              'seats', '[]'::jsonb
                                          ))
                               END AS groups
                    FROM (
                        SELECT g.gord,
                               CASE
                                   WHEN g.item->>'id' LIKE '%-tech' THEN g.item || jsonb_build_object(
                                           'parentId', regexp_replace(g.item->>'id', '-tech$', '-depts'),
                                           'attach', 'row-left',
                                           'line', 'support',
                                           'supportTo', jsonb_build_array(
                                                   regexp_replace(g.item->>'id', '-tech$', '-company'),
                                                   regexp_replace(g.item->>'id', '-tech$', '-office')))
                                   WHEN g.item->>'id' LIKE '%-expert' THEN g.item || jsonb_build_object(
                                           'parentId', regexp_replace(g.item->>'id', '-expert$', '-office'),
                                           'attach', 'row-right',
                                           'line', 'support',
                                           'supportTo', jsonb_build_array(
                                                   regexp_replace(g.item->>'id', '-expert$', '-company'),
                                                   regexp_replace(g.item->>'id', '-expert$', '-depts')))
                                   WHEN g.item->>'id' LIKE '%-depts' THEN (g.item - 'supportTo') || jsonb_build_object(
                                           'parentId', regexp_replace(g.item->>'id', '-depts$', '-office'),
                                           'attach', 'down',
                                           'line', 'lead')
                                   WHEN g.item->>'id' LIKE '%-office' THEN (g.item - 'supportTo') || jsonb_build_object(
                                           'parentId', regexp_replace(g.item->>'id', '-office$', '-company'),
                                           'attach', 'down',
                                           'line', 'lead')
                                   WHEN g.item->>'id' LIKE '%-company' THEN (g.item - 'supportTo') || jsonb_build_object(
                                           'parentId', regexp_replace(g.item->>'id', '-company$', '-group'),
                                           'attach', 'down',
                                           'line', 'lead')
                                   ELSE g.item
                               END AS group
                        FROM jsonb_array_elements(t.lv->'groups') WITH ORDINALITY AS g(item, gord)
                    ) AS one
                ) AS patched
            ) AS fixed
        ),
        true),
    updater = 'V360',
    update_time = CURRENT_TIMESTAMP
WHERE plan.deleted = false
  AND plan.name = '网络及信息系统安全突发事件专项应急预案'
  AND jsonb_typeof(plan.custom_fields->'command_org_template'->'levels') = 'array';

UPDATE dynamicbusiness.ent_emergentcy_plan_t1 AS plan
SET custom_fields = jsonb_set(
        plan.custom_fields,
        '{command_org_template,levels}',
        (
            SELECT jsonb_agg(
                jsonb_set(
                    t.lv,
                    '{links}',
                    jsonb_build_array(
                        jsonb_build_object('id', (t.lv->>'level') || '-lead-1', 'sourceId', (t.lv->>'level') || '-group', 'targetId', (t.lv->>'level') || '-company', 'kind', 'lead'),
                        jsonb_build_object('id', (t.lv->>'level') || '-lead-2', 'sourceId', (t.lv->>'level') || '-company', 'targetId', (t.lv->>'level') || '-office', 'kind', 'lead'),
                        jsonb_build_object('id', (t.lv->>'level') || '-lead-3', 'sourceId', (t.lv->>'level') || '-office', 'targetId', (t.lv->>'level') || '-depts', 'kind', 'lead'),
                        jsonb_build_object('id', (t.lv->>'level') || '-sup-1', 'sourceId', (t.lv->>'level') || '-tech', 'targetId', (t.lv->>'level') || '-company', 'kind', 'support'),
                        jsonb_build_object('id', (t.lv->>'level') || '-sup-2', 'sourceId', (t.lv->>'level') || '-tech', 'targetId', (t.lv->>'level') || '-office', 'kind', 'support'),
                        jsonb_build_object('id', (t.lv->>'level') || '-sup-3', 'sourceId', (t.lv->>'level') || '-tech', 'targetId', (t.lv->>'level') || '-depts', 'kind', 'support'),
                        jsonb_build_object('id', (t.lv->>'level') || '-sup-4', 'sourceId', (t.lv->>'level') || '-expert', 'targetId', (t.lv->>'level') || '-company', 'kind', 'support'),
                        jsonb_build_object('id', (t.lv->>'level') || '-sup-5', 'sourceId', (t.lv->>'level') || '-expert', 'targetId', (t.lv->>'level') || '-office', 'kind', 'support'),
                        jsonb_build_object('id', (t.lv->>'level') || '-sup-6', 'sourceId', (t.lv->>'level') || '-expert', 'targetId', (t.lv->>'level') || '-depts', 'kind', 'support')
                    ),
                    true)
                ORDER BY t.ord)
            FROM jsonb_array_elements(plan.custom_fields->'command_org_template'->'levels')
                     WITH ORDINALITY AS t(lv, ord)
        ),
        true),
    updater = 'V360',
    update_time = CURRENT_TIMESTAMP
WHERE plan.deleted = false
  AND plan.name = '网络及信息系统安全突发事件专项应急预案'
  AND jsonb_typeof(plan.custom_fields->'command_org_template'->'levels') = 'array';
