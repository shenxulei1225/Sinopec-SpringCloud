package cn.cheers.x.module.dynamicbusiness.service.operation;

/**
 * 业务操作效果：条件都通过后，随这次修改连带做的一步。
 *
 * 可以用 context.stage 写上由规则决定的字段（随本次保存一起落库），也可以调用别的能力（例如建工单）。
 * 来源同业务操作条件：标准规则（平台提供、带参数）或计算检查所在的业务模块。
 * 实现类注册成 Spring 组件即登记；业务操作表的 effects 列按 code() 选用，按填写顺序执行。
 * 禁止：自己另调一次实体保存。字段只经 stage 交给调用方写。
 */
public interface OperationEffect {

    /** 登记编码。全局唯一。 */
    String code();

    /** @param params 这条配置的参数；when 已经由登记表判断过 */
    void apply(OperationContext context, OperationRuleParams params);
}
