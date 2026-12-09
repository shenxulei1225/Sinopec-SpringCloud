-- 作业票目录已经建好，打开后筛选和对象都是「没有该操作权限」。
-- 这两栏看的是目录上的分类、实体授权，不是菜单授权。作业许可上已有的授权原样抄到作业票。
-- 页面布局的连线没有跟着目录抄过来。对象栏连到详情栏，点中一张票才有详情。
-- 不改作业许可自己的授权和连线。不把作业票登记成按场站归属。

INSERT INTO dynamicbusiness.dynamic_catalog_role_grant (
    role_id, registry_code, operation, creator, create_time, updater, update_time, deleted, tenant_id, subject
)
SELECT g.role_id, 'work_ticket', g.operation, 'V498', CURRENT_TIMESTAMP, 'V498', CURRENT_TIMESTAMP, false, g.tenant_id, g.subject
FROM dynamicbusiness.dynamic_catalog_role_grant g
WHERE g.deleted = false
  AND g.registry_code = 'work_permit'
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dynamic_catalog_role_grant own
      WHERE own.deleted = false
        AND own.tenant_id = g.tenant_id
        AND own.role_id = g.role_id
        AND own.registry_code = 'work_ticket'
        AND own.subject = g.subject
        AND own.operation = g.operation
  );

INSERT INTO dynamicbusiness.dm_data_tab_column_relation (
    entity_type_code, edge_id, from_column_identity, to_column_identity,
    relation_kind, from_type_code, to_type_code, relation_meta,
    creator, updater, deleted, tenant_id, layout_id
)
SELECT 'work_ticket',
       src.edge_id || '-ticket',
       src.from_column_identity,
       src.to_column_identity,
       src.relation_kind,
       replace(src.from_type_code, 'work_permit', 'work_ticket'),
       replace(src.to_type_code, 'work_permit', 'work_ticket'),
       src.relation_meta,
       'V498', 'V498', false, src.tenant_id, ticket.data_layout_id
FROM dynamicbusiness.dynamic_entity_type permit
JOIN dynamicbusiness.dynamic_entity_type ticket
  ON ticket.tenant_id = permit.tenant_id
 AND ticket.code = 'work_ticket'
 AND ticket.deleted = false
 AND ticket.data_layout_id IS NOT NULL
JOIN dynamicbusiness.dm_data_tab_column_relation src
  ON src.tenant_id = permit.tenant_id
 AND src.layout_id = permit.data_layout_id
 AND src.deleted = false
WHERE permit.deleted = false
  AND permit.code = 'work_permit'
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dm_data_tab_column_relation own
      WHERE own.deleted = false
        AND own.tenant_id = src.tenant_id
        AND own.layout_id = ticket.data_layout_id
        AND own.edge_id = src.edge_id || '-ticket'
  );

INSERT INTO dynamicbusiness.dm_data_tab_column_relation (
    entity_type_code, edge_id, from_column_identity, to_column_identity,
    relation_kind, from_type_code, to_type_code, relation_meta,
    creator, updater, deleted, tenant_id, layout_id
)
SELECT 'work_ticket',
       'edge-work-ticket-detail-' || ticket.tenant_id::text,
       'ENTITY:' || entity_col.tab_id,
       'DETAIL:' || detail_col.tab_id,
       'ENTITY_DETAIL',
       'work_ticket',
       'work_ticket',
       '{"edgeAction":"detail_follow","enabledInteractions":[]}'::jsonb,
       'V498', 'V498', false, ticket.tenant_id, ticket.data_layout_id
FROM dynamicbusiness.dynamic_entity_type ticket
JOIN dynamicbusiness.dm_data_tab_layout entity_col
  ON entity_col.layout_id = ticket.data_layout_id
 AND entity_col.tenant_id = ticket.tenant_id
 AND entity_col.deleted = false
 AND entity_col.column_kind = 'ENTITY'
JOIN dynamicbusiness.dm_data_tab_layout detail_col
  ON detail_col.layout_id = ticket.data_layout_id
 AND detail_col.tenant_id = ticket.tenant_id
 AND detail_col.deleted = false
 AND detail_col.column_kind = 'DETAIL'
WHERE ticket.deleted = false
  AND ticket.code = 'work_ticket'
  AND ticket.data_layout_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM dynamicbusiness.dm_data_tab_column_relation own
      WHERE own.deleted = false
        AND own.tenant_id = ticket.tenant_id
        AND own.layout_id = ticket.data_layout_id
        AND own.relation_kind = 'ENTITY_DETAIL'
  );
