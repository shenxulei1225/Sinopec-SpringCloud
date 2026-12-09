-- ============================================================================
-- standard · 08 作业安全依据
-- GB 30871-2022 一条；中国石化直接作业环节「7+1」八条。
-- 附件留空。正式全文由使用单位上传到本条的附件，本脚本不写入标准正文。
-- ============================================================================

SET search_path TO dynamicbusiness;

INSERT INTO ent_standard_t1 (
  tenant_id, entity_type_code, model_id, name, code, status,
  standard_no, standard_level, issuing_body, publish_year, summary, attachments,
  creator, deleted
)
SELECT
  1,
  'standard',
  m.id,
  v.name,
  v.code,
  1,
  v.standard_no,
  v.standard_level,
  v.issuing_body,
  v.publish_year,
  v.summary,
  NULL,
  'seed',
  false
FROM dynamic_model m
CROSS JOIN (
  VALUES
    (
      'std-gb-30871-2022',
      '危险化学品企业特殊作业安全规范',
      'GB 30871-2022',
      'NATIONAL',
      '国家市场监督管理总局 / 国家标准化管理委员会',
      2022,
      '规定动火、受限空间、盲板抽堵、高处、吊装、临时用电、动土、断路在作业前做危害分析、办理审批、落实措施和监护，作业完毕验收。特级动火和规定等级的吊装要预先编制并审批作业方案。2022年3月15日发布，10月1日实施，代替2014版。全文附件待上传本单位持有的正式文本。'
    ),
    (
      'std-sinopec-work-permit-2022',
      '中国石化作业许可管理规定',
      '中国石化作业许可管理规定（2022）',
      'ENTERPRISE',
      '中国石油化工集团有限公司',
      2022,
      '直接作业环节「7+1」里的总规定。计划作业提前预约，开票前做完作业安全分析，多种特殊作业分别办票，交叉作业指定协调人。2022年1月印发，4月1日起实施。公开宣贯材料未写文号，这里不用自编文号。全文附件待上传本单位持有的正式文本。'
    ),
    (
      'std-sinopec-hot-work-2022',
      '中国石化动火作业安全管理规定',
      '中国石化动火作业安全管理规定（2022）',
      'ENTERPRISE',
      '中国石油化工集团有限公司',
      2022,
      '「7+1」中的动火规定。承接作业许可总规定，写动火分级、方案、措施和审批。公开宣贯材料未写文号。全文附件待上传本单位持有的正式文本。'
    ),
    (
      'std-sinopec-confined-space-2022',
      '中国石化受限空间作业安全管理规定',
      '中国石化受限空间作业安全管理规定（2022）',
      'ENTERPRISE',
      '中国石油化工集团有限公司',
      2022,
      '「7+1」中的受限空间规定。承接作业许可总规定，写进入条件、检测、防护、监护和审批。公开宣贯材料未写文号。全文附件待上传本单位持有的正式文本。'
    ),
    (
      'std-sinopec-height-2022',
      '中国石化高处作业安全管理规定',
      '中国石化高处作业安全管理规定（2022）',
      'ENTERPRISE',
      '中国石油化工集团有限公司',
      2022,
      '「7+1」中的高处规定。承接作业许可总规定，写分级、防护和审批。公开宣贯材料未写文号。全文附件待上传本单位持有的正式文本。'
    ),
    (
      'std-sinopec-blind-2022',
      '中国石化盲板抽堵作业安全管理规定',
      '中国石化盲板抽堵作业安全管理规定（2022）',
      'ENTERPRISE',
      '中国石油化工集团有限公司',
      2022,
      '「7+1」中的盲板抽堵规定。承接作业许可总规定，写位置图、编号、抽堵分开办票和审批。公开宣贯材料未写文号。全文附件待上传本单位持有的正式文本。'
    ),
    (
      'std-sinopec-lifting-2022',
      '中国石化吊装作业安全管理规定',
      '中国石化吊装作业安全管理规定（2022）',
      'ENTERPRISE',
      '中国石油化工集团有限公司',
      2022,
      '「7+1」中的吊装规定。承接作业许可总规定，写分级、吊装方案和审批。公开宣贯材料未写文号。全文附件待上传本单位持有的正式文本。'
    ),
    (
      'std-sinopec-excavation-2022',
      '中国石化动土作业安全管理规定',
      '中国石化动土作业安全管理规定（2022）',
      'ENTERPRISE',
      '中国石油化工集团有限公司',
      2022,
      '「7+1」中的动土规定。承接作业许可总规定，写地下隐蔽物、方案图和审批。公开宣贯材料未写文号。全文附件待上传本单位持有的正式文本。'
    ),
    (
      'std-sinopec-temp-power-2022',
      '中国石化临时用电作业安全管理规定',
      '中国石化临时用电作业安全管理规定（2022）',
      'ENTERPRISE',
      '中国石油化工集团有限公司',
      2022,
      '「7+1」中的临时用电规定。承接作业许可总规定，写接线、保护和审批。公开宣贯材料未写文号。全文附件待上传本单位持有的正式文本。'
    )
) AS v(code, name, standard_no, standard_level, issuing_body, publish_year, summary)
WHERE m.deleted = false AND m.tenant_id = 1 AND m.code = 'standard'
  AND NOT EXISTS (
    SELECT 1 FROM ent_standard_t1 e
    WHERE e.deleted = false AND e.tenant_id = 1 AND e.code = v.code
  );

INSERT INTO dynamic_entity_category_relation_t1 (
  tenant_id, category_id, entity_type_code, entity_id, domain, sort, creator, deleted
)
SELECT
  1,
  cat.id,
  'standard',
  e.id,
  NULL,
  0,
  'seed',
  false
FROM ent_standard_t1 e
JOIN dynamic_category cat
  ON cat.deleted = false AND cat.tenant_id = 1
  AND cat.code = CASE e.standard_level
    WHEN 'NATIONAL' THEN 'cat-standard-national'
    WHEN 'INDUSTRY' THEN 'cat-standard-industry'
    WHEN 'ENTERPRISE' THEN 'cat-standard-enterprise'
    ELSE 'standard_root'
  END
WHERE e.deleted = false AND e.tenant_id = 1
  AND e.code IN (
    'std-gb-30871-2022',
    'std-sinopec-work-permit-2022',
    'std-sinopec-hot-work-2022',
    'std-sinopec-confined-space-2022',
    'std-sinopec-height-2022',
    'std-sinopec-blind-2022',
    'std-sinopec-lifting-2022',
    'std-sinopec-excavation-2022',
    'std-sinopec-temp-power-2022'
  )
  AND NOT EXISTS (
    SELECT 1 FROM dynamic_entity_category_relation_t1 r
    WHERE r.tenant_id = 1
      AND r.category_id = cat.id
      AND r.entity_type_code = 'standard'
      AND r.entity_id = e.id
      AND r.deleted = false
  );
