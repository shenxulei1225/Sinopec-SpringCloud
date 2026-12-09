package cn.cheers.x.module.dynamicbusiness.service.workorder;

import cn.cheers.x.module.dynamicbusiness.api.workorder.dto.WorkOrderCatalogCreateReqDTO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityCreateReqVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

import static cn.cheers.x.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.cheers.x.module.dynamicbusiness.enums.ErrorCodeConstants.WORK_ORDER_CATALOG_FACILITY_REQUIRED;
import static cn.cheers.x.module.dynamicbusiness.enums.ErrorCodeConstants.WORK_ORDER_CATALOG_MODEL_UNKNOWN;
import static cn.cheers.x.module.dynamicbusiness.enums.ErrorCodeConstants.WORK_ORDER_CATALOG_TEAM_REQUIRED;
import static cn.cheers.x.module.dynamicbusiness.enums.ErrorCodeConstants.WORK_ORDER_CATALOG_TITLE_REQUIRED;

/**
 * 派工只提交班组、场站和内容。工单状态留给默认「新建」。
 */
@Service
public class WorkOrderCatalogCreateServiceImpl implements WorkOrderCatalogCreateService {

    static final String CATALOG = "work_order";

    @Resource
    private EntityService entityService;
    @Resource
    private ModelMapper modelMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(WorkOrderCatalogCreateReqDTO req) {
        if (req == null || req.getAssigneeTeamId() == null || req.getAssigneeTeamId() <= 0) {
            throw exception(WORK_ORDER_CATALOG_TEAM_REQUIRED);
        }
        if (req.getFacilityId() == null || req.getFacilityId() <= 0) {
            throw exception(WORK_ORDER_CATALOG_FACILITY_REQUIRED);
        }
        if (!StringUtils.hasText(req.getTitle())) {
            throw exception(WORK_ORDER_CATALOG_TITLE_REQUIRED);
        }
        ModelDO model = requireModel(modelCode(req.getScope()));

        Map<String, Object> baseFields = new HashMap<>();
        baseFields.put("entityTypeCode", CATALOG);
        baseFields.put("modelId", model.getId());
        baseFields.put("name", req.getTitle().trim());
        baseFields.put("status", 1);
        baseFields.put(FacilityOwningFieldCodes.FIELD_CODE, FacilityOwningFieldCodes.toApiRef(req.getFacilityId()));

        Map<String, Object> customFields = new HashMap<>();
        customFields.put("work_order_team", req.getAssigneeTeamId());
        if (StringUtils.hasText(req.getWorkContent())) {
            customFields.put("work_order_content", req.getWorkContent().trim());
        }
        String stepChecks = WorkOrderStepChecks.initial(req.getStepSnapshotJson());
        if (stepChecks != null) {
            customFields.put(WorkOrderFieldCodes.STEP_CHECKS, stepChecks);
        }
        if (req.getAssetId() != null && req.getAssetId() > 0) {
            Map<String, Object> equipment = new HashMap<>();
            equipment.put("entityTypeCode", StringUtils.hasText(req.getAssetTypeCode())
                    ? req.getAssetTypeCode().trim() : "equipment");
            equipment.put("id", req.getAssetId());
            customFields.put("work_order_equipment", equipment);
        }

        EntityCreateReqVO create = new EntityCreateReqVO();
        create.setRegistryCode(CATALOG);
        create.setBaseFields(baseFields);
        create.setCustomFields(customFields);
        return entityService.create(create);
    }

    /**
     * 业务域对应工单目录里已经有的型号。消缺主单在维护里就是故障维修，用维修型号。
     */
    static String modelCode(String scope) {
        if (!StringUtils.hasText(scope)) {
            throw exception(WORK_ORDER_CATALOG_MODEL_UNKNOWN);
        }
        return switch (scope.trim()) {
            case "inspection", "patrol", "巡检" -> "work_order_patrol";
            case "repair", "维修", "corrective", "消缺" -> "work_order_repair";
            case "upkeep", "保养" -> "work_order_upkeep";
            case "review", "复核" -> "work_order_review";
            default -> throw exception(WORK_ORDER_CATALOG_MODEL_UNKNOWN);
        };
    }

    private ModelDO requireModel(String code) {
        ModelDO model = modelMapper.selectByCode(code);
        if (model == null || model.getId() == null || !CATALOG.equals(model.getEntityTypeCode())) {
            throw exception(WORK_ORDER_CATALOG_MODEL_UNKNOWN);
        }
        return model;
    }
}
