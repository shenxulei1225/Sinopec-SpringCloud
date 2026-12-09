package cn.cheers.x.module.dynamicbusiness.service.workorder;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityUpdateReqVO;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 执行页勾选工单步骤。
 *
 * <p>管什么：把勾选写进这条工单目录记录的步骤字段。</p>
 * <p>不管什么：开工、完工、工单状态。那些走业务操作。</p>
 * <p>禁止：往旧工单步骤表插一行；没有步骤列表时补一份。</p>
 */
@Service
public class WorkOrderStepCheckService {

    @Resource
    private EntityService entityService;

    @Transactional(rollbackFor = Exception.class)
    public void complete(Long id, String stepCode, Object result) {
        if (id == null || id <= 0) {
            throw new ServiceException(400, "工单无效");
        }
        if (!StringUtils.hasText(stepCode)) {
            throw new ServiceException(400, "请选择要勾选的步骤");
        }
        EntityRespVO entity = entityService.get(id, WorkOrderFieldCodes.DIRECTORY);
        if (entity == null || entity.getId() == null) {
            throw new ServiceException(404, "工单不存在");
        }
        Map<String, Object> custom = new LinkedHashMap<>();
        if (entity.getCustomFields() != null) {
            custom.putAll(entity.getCustomFields());
        }
        custom.put(WorkOrderFieldCodes.STEP_CHECKS,
                WorkOrderStepChecks.markCompleted(custom.get(WorkOrderFieldCodes.STEP_CHECKS), stepCode.trim(), result));

        Map<String, Object> base = new LinkedHashMap<>();
        if (entity.getBaseFields() != null) {
            base.putAll(entity.getBaseFields());
        }
        base.put("entityTypeCode", WorkOrderFieldCodes.DIRECTORY);

        EntityUpdateReqVO update = new EntityUpdateReqVO();
        update.setId(id);
        update.setRegistryCode(WorkOrderFieldCodes.DIRECTORY);
        update.setBaseFields(base);
        update.setCustomFields(custom);
        entityService.update(update);
    }
}
