package cn.cheers.x.module.dynamicbusiness.service.operation;

/**
 * 业务操作条件：提交前必须满足，不满足就抛错拒绝。
 *
 * 两种来源，接口相同：
 * - 标准规则：平台提供，带参数，任何目录都能在配置里选用（见 operation.rule 包）；
 * - 计算检查：业务模块写的代码，只放标准规则表达不了的计算，例如要问外部服务。
 * 实现类注册成 Spring 组件即登记；业务操作表的 criteria 列按 code() 选用。
 * 禁止：改记录、改 context 里的值。要写字段请做成业务操作效果。
 */
public interface OperationCriterion {

    /** 登记编码。全局唯一。 */
    String code();

    /**
     * 不满足时抛 ServiceException，信息直接给用户看。
     *
     * @param params 这条配置的参数；when 已经由登记表判断过，走到这里说明要执行
     */
    void check(OperationContext context, OperationRuleParams params);
}
