-- 告警策略的字段编码在 V315 已改成全称。专用表列名当时没跟着改。
-- 打开告警策略的数据页时，中间名单按字段编码选列。列还叫 fld_alm_002 时，查询失败，区段里只显示「系统异常」。
-- 这里只改列名，数据留在原列里。新列已经存在时跳过。

DO $$
DECLARE
  pair record;
  old_col text;
  new_col text;
  target text;
BEGIN
  CREATE TEMP TABLE _v505_strategy_column (
    tenant_id bigint NOT NULL,
    old_code text NOT NULL,
    new_code text NOT NULL,
    field_name text NOT NULL
  ) ON COMMIT DROP;

  INSERT INTO _v505_strategy_column (tenant_id, old_code, new_code, field_name) VALUES
    (1, 'F-9c3730c9b2fe4af8aa9547d8f0d59d97', 'alarm_rule_point_code', '点位编号'),
    (1, 'F-c417b06b0a2143c4bee0abeb84494f59', 'alarm_rule_compare_op', '比较方式'),
    (1, 'F-009abe402ebc4877b3ce4b50d7fa079e', 'alarm_rule_compare_value', '比较值'),
    (1, 'FLD-ALM-003', 'alarm_type', '告警类型'),
    (1, 'FLD-ALM-002', 'alarm_level', '告警级别'),
    (1, 'F-e2da7b2991d748c79a0180527eb7ab39', 'alarm_rule_device_model', '型号'),
    (1, 'F-e5e764d6d3a643b2a1795a0f09c197fd', 'alarm_rule_high_limit', '高于'),
    (1, 'F-26f1d3f90be042f68d5808dd3722b89e', 'alarm_rule_low_limit', '低于'),
    (1, 'F-1e512830a557451cbab3d1c6f72c2380', 'alarm_rule_high_recover', '高于恢复'),
    (1, 'F-400b9294618c497a8d10f8bd6a34345b', 'alarm_rule_low_recover', '低于恢复'),
    (123, 'F-607feecb66014aeb8c397a2eea5f0726', 'alarm_rule_point_code', '点位编号'),
    (123, 'F-5eb074d7eaa44d4f873c53ed8ccfc3eb', 'alarm_rule_compare_op', '比较方式'),
    (123, 'F-145b7fcffd144b8f9097238a0c84f3c1', 'alarm_rule_compare_value', '比较值'),
    (123, 'FLD-ALM-003', 'alarm_type', '告警类型'),
    (123, 'FLD-ALM-002', 'alarm_level', '告警级别'),
    (123, 'F-f7dfc6858cd6442197c93b22c08ec345', 'alarm_rule_device_model', '型号'),
    (123, 'F-7dce1ffaf2b3479aa1976f625e4cd451', 'alarm_rule_high_limit', '高于'),
    (123, 'F-52a7a4b98e914e76ad44308a4cdf6dec', 'alarm_rule_low_limit', '低于'),
    (123, 'F-9109adfb19074ae88d0c221765080b6a', 'alarm_rule_high_recover', '高于恢复'),
    (123, 'F-decd69b367944759b2723dffeaa72850', 'alarm_rule_low_recover', '低于恢复');

  FOR pair IN SELECT * FROM _v505_strategy_column LOOP
    target := 'ent_alarm_strategy_t' || pair.tenant_id;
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
