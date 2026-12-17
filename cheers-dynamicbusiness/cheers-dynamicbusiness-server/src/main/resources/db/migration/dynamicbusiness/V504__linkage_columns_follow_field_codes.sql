-- 联动目录的字段编码在 V315 已改成全称。专用表列名当时没跟着改。
-- 打开告警联动的数据页时，列表按字段编码选列。列还叫 f_f28221a9 时，查询失败，区段里只显示「系统异常」。
-- 这里只改列名，数据留在原列里。新列已经存在时跳过。

DO $$
DECLARE
  pair record;
  old_col text;
  new_col text;
  target text;
BEGIN
  CREATE TEMP TABLE _v504_linkage_column (
    tenant_id bigint NOT NULL,
    old_code text NOT NULL,
    new_code text NOT NULL,
    field_name text NOT NULL
  ) ON COMMIT DROP;

  INSERT INTO _v504_linkage_column (tenant_id, old_code, new_code, field_name) VALUES
    (1, 'F-fa1dabf80982452486c1b508c4fa619e', 'linkage_source', '联动来源'),
    (1, 'F-536fc0e7ddef4d848deae19df60aae78', 'linkage_trigger_mode', '触发方式'),
    (1, 'F-9f81ad6c87554a7b9f5501606ccb9843', 'linkage_action', '执行动作'),
    (1, 'F-cc44897a2fb94447bbb139f24cc4a4c6', 'linkage_mode', '联动方式'),
    (1, 'F-095195cbeec7457d8dbd6098e74f9a02', 'linkage_execution', '执行方式'),
    (1, 'F-951db3e2044842c28c2c0a96a76baaba', 'linkage_match_key', '配对依据'),
    (1, 'F-f9d22832fd5c4dacbbd76b6161e27155', 'linkage_match_target', '配对填到'),
    (1, 'F-3e317f98b4634931913a414f1e9cfad3', 'linkage_event_topics', '联动事件'),
    (123, 'F-f28221a960e44a05a02454b1b11563c1', 'linkage_source', '联动来源'),
    (123, 'F-4caa3bbacc99442b9cefdc192af6a362', 'linkage_trigger_mode', '触发方式'),
    (123, 'F-59784b7cbf854b509a8624165a7f0cee', 'linkage_action', '执行动作'),
    (123, 'F-471fe2c2cedc4181987e6fcdb5afc47c', 'linkage_mode', '联动方式'),
    (123, 'F-6fb90a47274748a3b708ad32a7dc4ce0', 'linkage_execution', '执行方式'),
    (123, 'F-1561ba7639244b4b80bd89b39153aeb8', 'linkage_match_key', '配对依据'),
    (123, 'F-6406a223a83747e5bae60dfdc5d4565e', 'linkage_match_target', '配对填到'),
    (123, 'F-52da82e319184f80b6cb40d030d5c017', 'linkage_event_topics', '联动事件');

  FOR pair IN SELECT * FROM _v504_linkage_column LOOP
    target := 'ent_linkage_t' || pair.tenant_id;
    IF to_regclass('dynamicbusiness.' || target) IS NULL THEN
      CONTINUE;
    END IF;
    old_col := lower(replace(pair.old_code, '-', '_'));
    new_col := lower(replace(pair.new_code, '-', '_'));
    IF EXISTS (
      SELECT 1 FROM information_schema.columns
      WHERE table_schema = 'dynamicbusiness' AND table_name = target AND column_name = new_col
    ) THEN
      CONTINUE;
    END IF;
    IF NOT EXISTS (
      SELECT 1 FROM information_schema.columns
      WHERE table_schema = 'dynamicbusiness' AND table_name = target AND column_name = old_col
    ) THEN
      CONTINUE;
    END IF;
    EXECUTE format('ALTER TABLE dynamicbusiness.%I RENAME COLUMN %I TO %I', target, old_col, new_col);
    EXECUTE format(
      'COMMENT ON COLUMN dynamicbusiness.%I.%I IS %L',
      target, new_col, pair.new_code || '（' || pair.field_name || '）');
  END LOOP;
END $$;
