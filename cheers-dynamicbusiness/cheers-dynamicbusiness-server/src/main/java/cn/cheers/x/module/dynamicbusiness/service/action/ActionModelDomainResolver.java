package cn.cheers.x.module.dynamicbusiness.service.action;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelFieldAssignmentDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelFieldAssignmentMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 执行动作的型号决定执行类型。
 *
 * 管什么：按型号读字段库「动作类型」的默认值，作为这条执行动作的执行类型。
 * 不管什么：写库。条件和效果拿到结果后各自处理。
 * 禁止：接受页面另传的执行类型；按名称猜类型。
 */
@Component
@RequiredArgsConstructor
public class ActionModelDomainResolver {

    static final String ACTION_ENTITY_TYPE = "action";
    static final String INTELLIGENT_ANALYSIS = "INTELLIGENT_ANALYSIS";
    private static final String ACTION_GROUP_MODEL = "action_group";

    private final ModelMapper modelMapper;
    private final ModelFieldAssignmentMapper modelFieldAssignmentMapper;

    /**
     * @return 执行类型，大写；动作组没有执行类型时返回空
     */
    public String resolveDomain(Long modelId) {
        ModelDO model = modelId == null ? null : modelMapper.selectById(modelId);
        if (model == null
                || Boolean.TRUE.equals(model.getDeleted())
                || !ACTION_ENTITY_TYPE.equalsIgnoreCase(model.getEntityTypeCode())) {
            throw new ServiceException(400, "请选择动作目录中的有效模型");
        }
        ModelFieldAssignmentDO domainAssignment = modelFieldAssignmentMapper
                .selectByModelCodeAndFieldCode(model.getCode(), ActionFieldCodes.ACTION_DOMAIN);
        String domain = trimmed(domainAssignment == null ? null : domainAssignment.getDefaultValue());
        if (domain == null && !ACTION_GROUP_MODEL.equals(model.getCode())) {
            throw new ServiceException(400, "动作模型没有配置字段库「动作类型」的默认值");
        }
        return domain;
    }

    private static String trimmed(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase();
    }
}
