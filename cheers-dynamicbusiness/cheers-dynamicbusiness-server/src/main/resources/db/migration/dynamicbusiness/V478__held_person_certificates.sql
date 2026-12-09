-- 给已经登记、工种对得上的外部施工人员补资质证书。
-- 管什么：每人按工种写一条或多条证书，持证人是这个人。证书类型名录那几条仍然不写持证人。
-- 不管什么：不给没有对应证书类型的工种造证。不改已有的类型名录。
-- 禁止：打开人员页面时再补证书。

INSERT INTO dynamicbusiness.ent_person_certificate_t1 (
    tenant_id, entity_type_code, model_id, name, status, custom_fields,
    holder_kind, external_worker_id,
    certificate_no, certificate_issuer,
    certificate_valid_from, certificate_valid_until, certificate_work_range,
    certificate_attachment,
    certificate_job_category, certificate_operation_item,
    certificate_initial_date, certificate_review_due, certificate_archive_no,
    certificate_issued_on,
    creator, updater, create_time, update_time, deleted
)
SELECT
    worker.tenant_id,
    'person_certificate',
    model.id,
    model.name,
    1,
    '{}'::jsonb,
    '外部施工人员',
    worker.id,
    src.certificate_no,
    '上海市应急管理局',
    DATE '2024-03-01',
    DATE '2029-02-28',
    src.work_range,
    jsonb_build_array(jsonb_build_object(
        'url', 'http://127.0.0.1:15080/admin-api/infra/file/29/get/certificate-scans/20261207/示例-石化-2024-001_1796612441634.jpg',
        'name', src.certificate_no || '.jpg',
        'mime', 'image/jpeg',
        'size', 71181
    ))::text,
    src.job_category,
    src.operation_item,
    src.initial_date,
    src.review_due,
    src.archive_no,
    src.issued_on,
    'V478',
    'V478',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    false
FROM (
    VALUES
        ('李敏', 'cert-welder', '示例-焊工-2024-001', '焊接', '焊接与热切割作业', '熔化焊接与热切割作业', DATE '2024-03-01', DATE '2027-03-01', '示例-档-焊工-001', NULL::date),
        ('李敏', 'cert-hot-work', '示例-动火-2024-001', '动火', '焊接与热切割作业', '熔化焊接与热切割作业', DATE '2024-03-01', DATE '2027-03-01', '示例-档-动火-001', NULL::date),
        ('赵宁', 'cert-electrician', '示例-电工-2024-001', '临时用电', '电工作业', '低压电工作业', DATE '2024-03-01', DATE '2027-03-01', '示例-档-电工-001', NULL::date),
        ('陈磊', 'cert-height', '示例-高处-2024-001', '高处', '高处作业', '登高架设作业', DATE '2024-03-01', DATE '2027-03-01', '示例-档-高处-001', NULL::date),
        ('许峰', 'cert-height', '示例-高处-2024-002', '高处', '高处作业', '高处安装、维护、拆除作业', DATE '2024-03-01', DATE '2027-03-01', '示例-档-高处-002', NULL::date),
        ('许峰', 'cert-electrician', '示例-电工-2024-002', '临时用电', '电工作业', '电力电缆作业', DATE '2024-03-01', DATE '2027-03-01', '示例-档-电工-002', NULL::date),
        ('何静', 'cert-electrician', '示例-电工-2024-003', '临时用电', '电工作业', '高压电工作业', DATE '2024-03-01', DATE '2027-03-01', '示例-档-电工-003', NULL::date),
        ('韩冬', 'cert-height', '示例-高处-2024-003', '高处', '高处作业', '高处安装、维护、拆除作业', DATE '2024-03-01', DATE '2027-03-01', '示例-档-高处-003', NULL::date),
        ('邵娜', 'cert-height', '示例-高处-2024-004', '高处', '高处作业', '高处安装、维护、拆除作业', DATE '2024-03-01', DATE '2027-03-01', '示例-档-高处-004', NULL::date),
        ('龚磊', 'cert-confined', '示例-受限-2024-001', '受限空间', NULL, NULL, NULL::date, NULL::date, NULL, DATE '2024-03-01')
) AS src(worker_name, model_code, certificate_no, work_range, job_category, operation_item, initial_date, review_due, archive_no, issued_on)
JOIN dynamicbusiness.ent_external_worker_t1 AS worker
  ON worker.deleted = false
 AND worker.tenant_id = 1
 AND worker.name = src.worker_name
JOIN dynamicbusiness.dynamic_model AS model
  ON model.deleted = false
 AND model.tenant_id = worker.tenant_id
 AND model.code = src.model_code
 AND model.entity_type_code = 'person_certificate'
WHERE NOT EXISTS (
    SELECT 1
    FROM dynamicbusiness.ent_person_certificate_t1 AS held
    WHERE held.deleted = false
      AND held.tenant_id = worker.tenant_id
      AND held.model_id = model.id
      AND held.external_worker_id = worker.id
);
