package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationEffect;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.springframework.stereotype.Component;

/**
 * 效果「把本次输入原样写进字段」（copy_input_value）。
 *
 * 发起操作的一方已经算好一份内容（例如启动响应时的指挥班子），作为本次输入交过来；本效果把它原样写进记录的字段。
 * 和「copy_input」的区别：copy_input 写成文字，输入空着也写成空；本效果保留列表、对象的结构，输入没给就不动这一栏。
 *
 * 参数：
 * - field：写到哪个字段
 * - input：读本次输入里的哪一项
 * - required：为 true 时输入没给就拒绝这次操作
 *
 * 不管什么：这份内容怎么算（由发起方算）；内容对不对（由条件或发起方核对）。
 * 禁止：输入没给时编一个空值写进去冒充已写。
 */
@Component
public class CopyInputValueEffect implements OperationEffect {

    @Override
    public String code() {
        return "copy_input_value";
    }

    @Override
    public void apply(OperationContext context, OperationRuleParams params) {
        String field = params.text("field");
        String input = params.text("input");
        Object value = context.inputValue(input);
        boolean missing = value == null || (value instanceof String text && text.isBlank());
        if (missing) {
            if (params.flag("required")) {
                throw new ServiceException(400, params.message("缺少输入 " + input));
            }
            return;
        }
        context.stage(field, value);
    }
}
