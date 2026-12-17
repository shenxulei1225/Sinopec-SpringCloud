-- 告警记录的字段编码在 V315 已改成全称。专用表列名当时没跟着改。
-- 打开视频监控时，告警统计按字段编码选列。列还叫 fld_alm_004 时，查询失败，页面只显示「系统异常」。
-- 这里只改列名，数据留在原列里。新列已经存在时跳过。

DO $$
DECLARE
  pair record;
  old_col text;
  new_col text;
  target text;
BEGIN
  CREATE TEMP TABLE _v503_alarm_column (
    tenant_id bigint NOT NULL,
    old_code text NOT NULL,
    new_code text NOT NULL,
    field_name text NOT NULL
  ) ON COMMIT DROP;

  INSERT INTO _v503_alarm_column (tenant_id, old_code, new_code, field_name) VALUES
    (1, 'FLD-ALM-002', 'alarm_level', '告警级别'),
    (1, 'FLD-ALM-003', 'alarm_type', '告警类型'),
    (1, 'FLD-ALM-005', 'alarm_content', '告警内容'),
    (1, 'FLD-ALM-006', 'alarm_handling_status', '告警状态'),
    (1, 'F-6ab7b01899354ff4a06b39b9e39f842c', 'alarm_device', '告警设备'),
    (1, 'F-489d1bdcccb2443ba05fbb14cdcc751d', 'alarm_location', '告警位置'),
    (1, 'F-731170cd0cb54c78a961e06a2b8cd49c', 'alarm_trigger_value', '触发值'),
    (1, 'F-ab8046d1cf684e2092c9ec69aae5631f', 'alarm_threshold', '告警阈值'),
    (1, 'F-daaef832ab79497abf15a3eb0bea15aa', 'alarm_point', '告警点位'),
    (1, 'F-8fc43c2efd40458183c5f4171d98f7e8', 'alarm_review_status', '复核状态'),
    (1, 'F-b2475c32df0243a19a5826a80e9a83df', 'alarm_handling_trace', '处理脉络'),
    (1, 'F-f56445f73fbf4c4aa47254f7c54f8ef2', 'alarm_shelved_until', '搁置到'),
    (1, 'F-08bfa490a40347a3b7ad45ec1ca616bd', 'alarm_cause', '原因'),
    (1, 'F-0e2f905cc8c14269b39987af8cb6aec1', 'alarm_consequence', '后果'),
    (1, 'F-8fabce0dfb2d449694d4f11920758537', 'alarm_linkage_note', '联动'),
    (1, 'F-8bc358ba7e6a4d25bb40eec445eba431', 'alarm_response_time', '允许响应时间'),
    (123, 'FLD-ALM-002', 'alarm_level', '告警级别'),
    (123, 'FLD-ALM-003', 'alarm_type', '告警类型'),
    (123, 'FLD-ALM-004', 'alarm_time', '告警时间'),
    (123, 'FLD-ALM-005', 'alarm_content', '告警内容'),
    (123, 'FLD-ALM-006', 'alarm_handling_status', '告警状态'),
    (123, 'F-88253b49dad345858054f28c4948edd3', 'alarm_device', '告警设备'),
    (123, 'F-5af2392021e74edab4cf0f66753cdebb', 'alarm_location', '告警位置'),
    (123, 'F-37e536267f4c44e38d515b54b56ab971', 'alarm_trigger_value', '触发值'),
    (123, 'F-a5bf04585ade4e9fa1ebd10021c86ed9', 'alarm_threshold', '告警阈值'),
    (123, 'F-76bedb6664ae4bd79c9030b7998f51ef', 'alarm_point', '告警点位'),
    (123, 'F-eab3948990634cea86b887e0585e19a4', 'alarm_review_status', '复核状态'),
    (123, 'F-0a7c20b65036496c8df8e2da5349ca0b', 'alarm_handling_trace', '处理脉络'),
    (123, 'F-cee97990fca94209843b87ca2b3022e5', 'alarm_shelved_until', '搁置到'),
    (123, 'F-f1c520f1adfa4afd9f828d6eaa454aef', 'alarm_cause', '原因'),
    (123, 'F-b18fc54d36cd4e1baa0a8e6bfd2ef282', 'alarm_consequence', '后果'),
    (123, 'F-168c5cd4638e4da5b97ed76727cc63f0', 'alarm_linkage_note', '联动'),
    (123, 'F-393a05185f6b4617a7edacaa30379a24', 'alarm_response_time', '允许响应时间'),
    (125, 'F-fc48518df33248019760c25715db8b72', 'alarm_level', '告警级别'),
    (125, 'F-f9c0df2aa7494d97ab8c3e8f88760e59', 'alarm_content', '告警内容'),
    (125, 'F-f67441c0cc724e21a77484a0cc25c482', 'alarm_handling_status', '处理状态'),
    (125, 'F-5076c819d088428cab795fc89331e662', 'alarm_device', '告警设备'),
    (125, 'F-5a415b6a488e4611b6270c258634f01a', 'alarm_location', '告警位置'),
    (125, 'F-a698e49863f84df89271b73f790af191', 'alarm_trigger_value', '触发值'),
    (125, 'F-416a5295113447e38304cf3ffd8552e2', 'alarm_threshold', '告警阈值'),
    (125, 'F-a1d19dbfccbd48d59619f400e321865f', 'alarm_point', '告警点位');

  FOR pair IN SELECT * FROM _v503_alarm_column LOOP
    target := 'ent_alarm_t' || pair.tenant_id;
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
