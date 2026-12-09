-- 标准作业挂到浏览大类上。页面读的是实体与分类的关联（一对多），不是分类即实体的一对一绑定。
-- 已有绑定指向焊接、收发油、天然气、设备检查等大类。这里按那个大类补关联。
-- 总根和已删除文件夹上的旧关联去掉，避免作业只显示在「标准作业」根上。
-- 一对一绑定会把整个大类当成某一条作业，补完关联后删掉。

DO $$
DECLARE
    rec record;
    v_rel text;
    v_link text;
    v_work text;
BEGIN
    FOR rec IN
        SELECT tenant_id FROM dynamicbusiness.dynamic_entity_type
        WHERE deleted = false AND code = 'standard_work'
    LOOP
        v_rel := 'dynamic_entity_category_relation_t' || rec.tenant_id::text;
        v_link := 'dynamic_category_entity_link_t' || rec.tenant_id::text;
        v_work := 'ent_standard_work_t' || rec.tenant_id::text;
        IF to_regclass('dynamicbusiness.' || v_rel) IS NULL
           OR to_regclass('dynamicbusiness.' || v_link) IS NULL
           OR to_regclass('dynamicbusiness.' || v_work) IS NULL THEN
            CONTINUE;
        END IF;

        EXECUTE format($c$
            UPDATE dynamicbusiness.%I r
            SET deleted = false,
                sort = src.sort_no,
                updater = 'V379',
                update_time = CURRENT_TIMESTAMP
            FROM (
                SELECT e.id AS entity_id, l.category_id, COALESCE(e.sort, 0) AS sort_no
                FROM dynamicbusiness.%I e
                JOIN dynamicbusiness.%I l
                  ON l.entity_id = e.id AND l.deleted = false AND l.entity_type_code = 'standard_work'
                JOIN dynamicbusiness.dynamic_category c
                  ON c.id = l.category_id AND c.deleted = false AND c.tenant_id = %s
                 AND c.code LIKE 'sw-cat-%%'
                WHERE e.deleted = false
            ) src
            WHERE r.tenant_id = %s
              AND r.entity_type_code = 'standard_work'
              AND r.entity_id = src.entity_id
              AND r.category_id = src.category_id
              AND r.deleted = true
        $c$, v_rel, v_work, v_link, rec.tenant_id, rec.tenant_id);

        EXECUTE format($c$
            INSERT INTO dynamicbusiness.%I (
                entity_id, category_id, entity_type_code, sort,
                creator, updater, deleted, tenant_id, domain)
            SELECT src.entity_id, src.category_id, 'standard_work', src.sort_no,
                   'V379', 'V379', false, %s, ''
            FROM (
                SELECT e.id AS entity_id, l.category_id, COALESCE(e.sort, 0) AS sort_no
                FROM dynamicbusiness.%I e
                JOIN dynamicbusiness.%I l
                  ON l.entity_id = e.id AND l.deleted = false AND l.entity_type_code = 'standard_work'
                JOIN dynamicbusiness.dynamic_category c
                  ON c.id = l.category_id AND c.deleted = false AND c.tenant_id = %s
                 AND c.code LIKE 'sw-cat-%%'
                WHERE e.deleted = false
            ) src
            WHERE NOT EXISTS (
                SELECT 1 FROM dynamicbusiness.%I own
                WHERE own.tenant_id = %s
                  AND own.entity_type_code = 'standard_work'
                  AND own.entity_id = src.entity_id
                  AND own.category_id = src.category_id
            )
        $c$, v_rel, rec.tenant_id, v_work, v_link, rec.tenant_id, v_rel, rec.tenant_id);

        EXECUTE format($c$
            DELETE FROM dynamicbusiness.%I r
            USING dynamicbusiness.dynamic_category c
            WHERE r.category_id = c.id
              AND r.entity_type_code = 'standard_work'
              AND r.tenant_id = %s
              AND (c.deleted = true OR c.code = 'standard_work_root' OR c.code = 'standard_work_folder')
        $c$, v_rel, rec.tenant_id);

        EXECUTE format($c$
            DELETE FROM dynamicbusiness.%I
            WHERE entity_type_code = 'standard_work'
        $c$, v_link);
    END LOOP;
END $$;
