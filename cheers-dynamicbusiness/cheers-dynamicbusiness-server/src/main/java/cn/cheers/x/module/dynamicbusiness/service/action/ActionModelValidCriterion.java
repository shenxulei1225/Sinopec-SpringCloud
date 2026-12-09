package cn.cheers.x.module.dynamicbusiness.service.action;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.intelligentanalysis.api.IntelligentAnalysisApi;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationCriterion;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 计算检查 action_model_valid：新建执行动作、或修改时换了型号，型号必须能定出执行类型。
 *
 * 智能分析动作必须选分析能力，而且要问智能分析服务这项能力现在可用；其它动作不能带分析能力，
 * 换成别的类型时用户要先清掉原来选的分析能力。要问外部服务，标准规则表达不了，所以写成代码。
 * 挂在执行动作目录的默认「新建」「修改」上。修改但没换型号时不核对。
 * 不管什么：执行类型写入，由标准效果 model_default 按型号默认值写。
 */
@Component
@RequiredArgsConstructor
public class ActionModelValidCriterion implements OperationCriterion {

    private final ActionModelDomainResolver domainResolver;
    private final IntelligentAnalysisApi intelligentAnalysisApi;

    @Override
    public String code() {
        return "action_model_valid";
    }

    @Override
    public void check(OperationContext context, OperationRuleParams params) {
        if (!context.isCreate() && !context.modelChanged()) {
            return;
        }
        String domain = domainResolver.resolveDomain(context.modelId());
        Long capabilityId = longValue(context.fieldValue(ActionFieldCodes.ANALYSIS_CAPABILITY_ID));
        if (!ActionModelDomainResolver.INTELLIGENT_ANALYSIS.equals(domain)) {
            if (capabilityId != null) {
                throw new ServiceException(400, "只有智能分析动作可以选择分析能力");
            }
            return;
        }
        if (capabilityId == null) {
            throw new ServiceException(400, "创建智能分析动作时必须选择分析能力");
        }
        CommonResult<Boolean> available = intelligentAnalysisApi.requireAvailable(capabilityId);
        if (available == null || !available.isSuccess()) {
            Integer code = available == null ? null : available.getCode();
            throw new ServiceException(code == null ? 500 : code,
                    available != null && StringUtils.hasText(available.getMsg())
                            ? available.getMsg()
                            : "分析服务没有确认这项能力可用");
        }
    }

    private static Long longValue(Object value) {
        try {
            String text = OperationContext.textOf(value);
            return text.isEmpty() ? null : Long.parseLong(text);
        } catch (NumberFormatException ex) {
            throw new ServiceException(400, "智能分析能力编号无效");
        }
    }
}
