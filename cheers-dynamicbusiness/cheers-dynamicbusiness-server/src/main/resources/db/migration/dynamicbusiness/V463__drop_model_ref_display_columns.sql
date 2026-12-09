-- 多选引用显示哪些列，记在每一页的详情栏配置上，不记在型号字段上。
-- 这一列是上一版误加在型号分配上的。删掉，避免两页共用同一组列。

ALTER TABLE dynamicbusiness.dynamic_model_field_assignment
    DROP COLUMN IF EXISTS display_columns;
