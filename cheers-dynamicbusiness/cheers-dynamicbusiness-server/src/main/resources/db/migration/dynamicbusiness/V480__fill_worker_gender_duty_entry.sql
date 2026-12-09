-- 补外部施工人员已经空着的性别、职务和进场日期。
-- 管什么：给已经登记的人写上这三列。职务是岗位，不改工种。
-- 不管什么：不改证书。不给证书加进场日期。
-- 禁止：打开页面时再补这些值。

UPDATE dynamicbusiness.ent_external_worker_t1
SET gender = CASE name
        WHEN '李敏' THEN '女'
        WHEN '孙洁' THEN '女'
        WHEN '吴兰' THEN '女'
        WHEN '冯雪' THEN '女'
        WHEN '何静' THEN '女'
        WHEN '丁悦' THEN '女'
        WHEN '彭丽' THEN '女'
        WHEN '唐敏' THEN '女'
        WHEN '邵娜' THEN '女'
        ELSE '男'
    END,
    job_duty = CASE trade
        WHEN '施工负责人' THEN '项目经理'
        WHEN '电气设计' THEN '设计员'
        WHEN '结构设计' THEN '设计员'
        WHEN '工艺设计' THEN '设计员'
        WHEN '管道设计' THEN '设计员'
        WHEN '智能化设计' THEN '设计员'
        WHEN '弱电设计' THEN '设计员'
        WHEN '调试工' THEN '工程师'
        WHEN '报警调试' THEN '工程师'
        WHEN '系统集成' THEN '工程师'
        WHEN '软件实施' THEN '工程师'
        ELSE '施工员'
    END,
    entry_date = DATE '2026-03-01',
    updater = 'V480',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND tenant_id = 1
  AND (gender IS NULL OR btrim(gender) = '')
  AND (job_duty IS NULL OR btrim(job_duty) = '');
