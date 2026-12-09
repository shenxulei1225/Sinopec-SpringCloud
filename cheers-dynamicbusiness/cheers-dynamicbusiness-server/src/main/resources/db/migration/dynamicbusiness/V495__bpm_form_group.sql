-- 自定义表单按分组列出。分组写在表单上。
-- 已经在的应急表归到应急。十张安全作业票归到作业票。
-- 不在打开页面时按名称再猜一遍。

ALTER TABLE public.bpm_form ADD COLUMN IF NOT EXISTS form_group varchar(64);

UPDATE public.bpm_form
SET form_group = '作业票',
    updater = 'V495',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND name IN (
      '动火安全作业票',
      '受限空间安全作业票',
      '盲板抽堵安全作业票',
      '高处安全作业票',
      '吊装安全作业票',
      '临时用电安全作业票',
      '动土安全作业票',
      '断路安全作业票',
      '管线打开作业票',
      '射线探伤作业票'
  );

UPDATE public.bpm_form
SET form_group = '应急',
    updater = 'V495',
    update_time = CURRENT_TIMESTAMP
WHERE deleted = false
  AND (form_group IS NULL OR btrim(form_group) = '');
