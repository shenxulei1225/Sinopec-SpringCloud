-- 人员列表、单位列表、单位资质列表是人员资质列表模板的实例。
-- 打开页面时读模板上的展示列，再加上本栏自己的差量。
-- V472 把人员要显示的列写进了整份配置，实例不读那一份，于是人员列表跟着模板显示证书列。
-- 管什么：把本栏已经写下的展示列抄进差量。人员资质那一页仍用模板上的证书列。
-- 不管什么：不改关系图连线。不改人员身上的字段。
-- 禁止：打开页面时再改这些列。

UPDATE platformresource.pr_component_props AS props
SET props_override = jsonb_set(
        CASE
            WHEN props.props_override IS NULL OR btrim(props.props_override) = '' THEN '{}'::jsonb
            ELSE props.props_override::jsonb
        END,
        '{displayContent}',
        props.props::jsonb -> 'displayContent'
    )::text,
    updater = 'V474',
    update_time = CURRENT_TIMESTAMP
WHERE props.deleted = false
  AND props.is_template = false
  AND props.template_id IN (18027, 18057)
  AND jsonb_typeof(props.props::jsonb -> 'displayContent') = 'array'
  AND (
      props.props_override IS NULL
      OR btrim(props.props_override) = ''
      OR NOT (props.props_override::jsonb ? 'displayContent')
  );
