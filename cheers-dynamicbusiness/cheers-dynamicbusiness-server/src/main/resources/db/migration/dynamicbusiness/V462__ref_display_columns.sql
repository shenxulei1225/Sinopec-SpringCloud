-- 多选引用在这个型号的详情里显示哪些列。
-- 管什么：记下勾中的对方字段编码。
-- 不管什么：不改对方目录自己的列表展示列。不改详情栏的标题和页签。
-- 空着表示还没勾。详情仍用对方目录已经勾选的列表展示列。

ALTER TABLE dynamicbusiness.dynamic_model_field_assignment
    ADD COLUMN IF NOT EXISTS display_columns text;

COMMENT ON COLUMN dynamicbusiness.dynamic_model_field_assignment.display_columns IS
    '多选引用在详情里显示的列。JSON 数组，元素是对方目录的字段编码。空表示还没勾。';
