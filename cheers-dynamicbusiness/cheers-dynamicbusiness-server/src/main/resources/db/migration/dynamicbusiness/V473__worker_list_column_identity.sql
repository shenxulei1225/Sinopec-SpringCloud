-- 外部施工人员的人员列表和人员资质的证书列表用了同一个栏编号。
-- 人员列表因此读到证书页的展示列。
-- 管什么：给人员列表换一个自己的栏编号，并改这一页上指向这个栏的筛选线。
-- 不管什么：不改人员资质那一页的栏。不改单位到人员这条筛选的方向。
-- 禁止：打开页面时再改连线。

UPDATE dynamicbusiness.dm_data_tab_layout
SET tab_id = 'tab-v473worker',
    updater = 'V473',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND column_kind = 'ENTITY'
  AND tab_id = 'tab-b2eeb736'
  AND column_meta->>'entityEntityTypeCode' = 'external_worker'
  AND layout_id IN (
      SELECT data_layout_id
      FROM dynamicbusiness.dynamic_entity_type
      WHERE deleted = false AND code = 'external_worker' AND data_layout_id IS NOT NULL
  );

UPDATE dynamicbusiness.dm_data_tab_column_relation
SET from_column_identity = replace(from_column_identity, 'ENTITY:tab-b2eeb736', 'ENTITY:tab-v473worker'),
    to_column_identity = replace(to_column_identity, 'ENTITY:tab-b2eeb736', 'ENTITY:tab-v473worker'),
    updater = 'V473',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND layout_id IN (
      SELECT data_layout_id
      FROM dynamicbusiness.dynamic_entity_type
      WHERE deleted = false AND code = 'external_worker' AND data_layout_id IS NOT NULL
  )
  AND (
      from_column_identity LIKE '%ENTITY:tab-b2eeb736%'
      OR to_column_identity LIKE '%ENTITY:tab-b2eeb736%'
  );
