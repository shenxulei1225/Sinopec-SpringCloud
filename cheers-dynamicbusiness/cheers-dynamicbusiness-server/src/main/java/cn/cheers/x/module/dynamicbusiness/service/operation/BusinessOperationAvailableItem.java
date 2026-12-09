package cn.cheers.x.module.dynamicbusiness.service.operation;

import java.util.List;

/**
 * 一条记录当前能不能做某个业务操作（给详情按钮条用）。
 *
 * @param enabled         true 时按钮可点；false 时 disabledReason 说明为什么不能点
 * @param disabledReason  不能点时给用户看的原因；能点时为空
 */
public record BusinessOperationAvailableItem(
        String operationCode,
        String operationName,
        boolean enabled,
        String disabledReason,
        List<BusinessOperationDefinition.ExtraInput> extraInputs,
        List<BusinessOperationDefinition.EditableField> editableFields,
        String toState
) {
}
