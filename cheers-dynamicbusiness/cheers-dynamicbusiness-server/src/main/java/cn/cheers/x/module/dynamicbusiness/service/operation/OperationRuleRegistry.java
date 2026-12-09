package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 已登记的业务操作条件和效果。
 *
 * 管什么：读业务操作上配置的规则列表，按 rule 找到实现；when 不满足的跳过，其余按顺序执行。
 * 不管什么：每条规则怎么判断、写什么，那些在标准规则或业务模块的计算检查里。
 * 禁止：找不到规则时跳过。配置写了没登记的规则就报错，让缺口看得见。
 */
@Component
public class OperationRuleRegistry implements SmartInitializingSingleton {

    private final Map<String, OperationCriterion> criteria = new LinkedHashMap<>();
    private final Map<String, OperationEffect> effects = new LinkedHashMap<>();
    private final ObjectProvider<OperationCriterion> criterionBeans;
    private final ObjectProvider<OperationEffect> effectBeans;

    /** 效果会用到实体保存，实体保存又用到本登记表，所以等全部组件建好后再收集。 */
    public OperationRuleRegistry(ObjectProvider<OperationCriterion> criterionBeans,
                                 ObjectProvider<OperationEffect> effectBeans) {
        this.criterionBeans = criterionBeans;
        this.effectBeans = effectBeans;
    }

    /** 启动完成时收集。编码重复登记就让启动失败。 */
    @Override
    public void afterSingletonsInstantiated() {
        for (OperationCriterion bean : criterionBeans) {
            if (criteria.putIfAbsent(bean.code(), bean) != null) {
                throw new IllegalStateException("业务操作条件编码重复登记：" + bean.code());
            }
        }
        for (OperationEffect bean : effectBeans) {
            if (effects.putIfAbsent(bean.code(), bean) != null) {
                throw new IllegalStateException("业务操作效果编码重复登记：" + bean.code());
            }
        }
    }

    /** 逐条核对。第一条不满足就抛错。 */
    public void checkAll(String criteriaJson, OperationContext context) {
        for (OperationRuleParams params : OperationRuleParams.parseList(criteriaJson)) {
            OperationCriterion criterion = criteria.get(params.rule());
            if (criterion == null) {
                throw new ServiceException(400, "业务操作配置了未登记的条件：" + params.rule());
            }
            if (params.applies(context)) {
                criterion.check(context, params);
            }
        }
    }

    /** 按填写顺序执行效果。 */
    public void applyAll(String effectsJson, OperationContext context) {
        for (OperationRuleParams params : OperationRuleParams.parseList(effectsJson)) {
            OperationEffect effect = effects.get(params.rule());
            if (effect == null) {
                throw new ServiceException(400, "业务操作配置了未登记的效果：" + params.rule());
            }
            if (params.applies(context)) {
                effect.apply(context, params);
            }
        }
    }

    /** 配置页规则目录：已登记的条件编码。 */
    public List<String> listCriterionCodes() {
        return List.copyOf(criteria.keySet());
    }

    /** 配置页规则目录：已登记的效果编码。 */
    public List<String> listEffectCodes() {
        return List.copyOf(effects.keySet());
    }

    /**
     * 保存定义前：JSON 里每条 rule 必须已登记。
     *
     * @param criteriaSide true 校验条件表，false 校验效果表
     */
    public void assertRegisteredRules(String rulesJson, boolean criteriaSide) {
        for (OperationRuleParams params : OperationRuleParams.parseList(rulesJson)) {
            String rule = params.rule();
            if (rule.isEmpty()) {
                throw new ServiceException(400, "条件/效果里有一条没写 rule");
            }
            if (criteriaSide) {
                if (!criteria.containsKey(rule)) {
                    throw new ServiceException(400, "未登记的条件：" + rule);
                }
            } else if (!effects.containsKey(rule)) {
                throw new ServiceException(400, "未登记的效果：" + rule);
            }
        }
    }

    static List<String> split(String csv) {
        List<String> codes = new ArrayList<>();
        if (csv == null) {
            return codes;
        }
        for (String part : csv.split(",")) {
            String code = part.trim();
            if (!code.isEmpty()) {
                codes.add(code);
            }
        }
        return codes;
    }
}
