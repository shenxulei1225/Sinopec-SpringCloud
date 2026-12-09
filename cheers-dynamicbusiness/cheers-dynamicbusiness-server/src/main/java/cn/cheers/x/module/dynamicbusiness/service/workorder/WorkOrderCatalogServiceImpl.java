package cn.cheers.x.module.dynamicbusiness.service.workorder;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogCompleteReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogCreateReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogPageReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogRespVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.framework.tenant.TenantPhysicalTableNames;
import cn.cheers.x.module.dynamicbusiness.service.category.CategoryUserRelationService;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import cn.cheers.x.module.dynamicbusiness.service.tenantcapability.CatalogBusinessEnablementGate;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import jakarta.annotation.Resource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 工单目录查询。写入已迁到业务操作。
 *
 * 管什么：分页、详情；字段只认 WorkOrderFieldCodes。
 * 不管什么：领走、开工、完工、派工建单。
 * 禁止：按中文名称找字段；再打开写路径接口。
 */
@Service
public class WorkOrderCatalogServiceImpl implements WorkOrderCatalogService {

    static final String CATALOG = WorkOrderFieldCodes.DIRECTORY;

    private static final String WRITE_MOVED =
            "工单写入已迁到业务操作，请调用 /dynamicbusiness/operation/execute";

    @Resource
    private EntityService entityService;
    @Resource
    private CatalogBusinessEnablementGate catalogBusinessEnablementGate;
    @Resource
    private ModelMapper modelMapper;
    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private CategoryUserRelationService categoryUserRelationService;

    @Override
    @Deprecated
    public Long create(WorkOrderCatalogCreateReqVO reqVO) {
        throw new ServiceException(400, WRITE_MOVED);
    }

    @Override
    public WorkOrderCatalogRespVO get(Long id) {
        return toResp(requireEntity(id));
    }

    @Override
    public PageResult<WorkOrderCatalogRespVO> page(WorkOrderCatalogPageReqVO reqVO) {
        catalogBusinessEnablementGate.assertOpenedAtFacility(CATALOG, reqVO.getFacilityId());
        String domain = requireDomain(reqVO.getDomain());
        int pageSize = reqVO.getPageSize() == null ? 200 : Math.min(reqVO.getPageSize(), 200);
        String table = TenantPhysicalTableNames.entityPhysicalTable(CATALOG);
        List<WorkOrderCatalogRespVO> rows;
        try {
            rows = jdbcTemplate.query(
                    "SELECT id, name, domain, custom_fields, create_time FROM " + table
                            + " WHERE deleted = FALSE AND domain = ? AND facility_id = ?"
                            + " ORDER BY create_time DESC, id DESC LIMIT ?",
                    (rs, rowNum) -> {
                        WorkOrderCatalogRespVO vo = mapRow(
                                rs.getLong("id"),
                                rs.getString("name"),
                                rs.getString("domain"),
                                parseCustom(rs.getString("custom_fields")));
                        vo.setCreateTime(rs.getString("create_time"));
                        return vo;
                    },
                    domain, reqVO.getFacilityId(), pageSize);
        } catch (DataAccessException ex) {
            throw new ServiceException(400, "工单目录还没有建好");
        }
        List<WorkOrderCatalogRespVO> filtered = new ArrayList<>();
        for (WorkOrderCatalogRespVO row : rows) {
            if (Boolean.TRUE.equals(reqVO.getUnassignedOnly()) && row.getAssigneeUserId() != null) {
                continue;
            }
            if (Boolean.TRUE.equals(reqVO.getScheduledOnly())
                    && (!StringUtils.hasText(row.getPlannedStartTime())
                    || !StringUtils.hasText(row.getPlannedFinishTime()))) {
                continue;
            }
            filtered.add(row);
        }
        if (Boolean.TRUE.equals(reqVO.getForExecutor())) {
            Long userId = SecurityFrameworkUtils.getLoginUserId();
            if (userId == null) {
                throw new ServiceException(403, "请先登录");
            }
            Set<Long> myTeams = new HashSet<>(categoryUserRelationService.listCategoryIds(userId));
            filtered.removeIf(row -> !visibleToExecutor(row, userId, myTeams));
        }
        return new PageResult<>(filtered, (long) filtered.size());
    }

    @Override
    @Deprecated
    public void start(Long id) {
        throw new ServiceException(400, WRITE_MOVED);
    }

    @Override
    @Deprecated
    public void complete(WorkOrderCatalogCompleteReqVO reqVO) {
        throw new ServiceException(400, WRITE_MOVED);
    }

    @Override
    @Deprecated
    public void claim(Long id) {
        throw new ServiceException(400, WRITE_MOVED);
    }

    @Override
    @Deprecated
    public void assign(Long id, Long assigneeUserId) {
        throw new ServiceException(400, WRITE_MOVED);
    }

    @Override
    @Deprecated
    public void release(Long id) {
        throw new ServiceException(400, WRITE_MOVED);
    }

    private static boolean visibleToExecutor(WorkOrderCatalogRespVO row, Long userId, Set<Long> myTeams) {
        if (userId.equals(row.getAssigneeUserId())) {
            return true;
        }
        return row.getAssigneeUserId() == null
                && row.getAssigneeTeamId() != null
                && myTeams.contains(row.getAssigneeTeamId());
    }

    private WorkOrderCatalogRespVO toResp(EntityRespVO entity) {
        Map<String, Object> custom = new LinkedHashMap<>();
        if (entity.getCustomFields() != null) {
            custom.putAll(entity.getCustomFields());
        }
        if (entity.getBaseFields() != null) {
            for (Map.Entry<String, Object> entry : entity.getBaseFields().entrySet()) {
                custom.putIfAbsent(entry.getKey(), entry.getValue());
            }
        }
        WorkOrderCatalogRespVO vo = mapRow(entity.getId(), entity.getName(), domainOf(entity), custom);
        vo.setCreateTime(entity.getCreateTime() == null ? null : String.valueOf(entity.getCreateTime()));
        return vo;
    }

    private WorkOrderCatalogRespVO mapRow(Long id, String name, String domain, Map<String, Object> custom) {
        WorkOrderCatalogRespVO vo = new WorkOrderCatalogRespVO();
        vo.setId(id);
        vo.setTitle(name);
        vo.setScope(domain);
        vo.setStatus(text(custom, WorkOrderFieldCodes.STATUS));
        vo.setWorkContent(text(custom, WorkOrderFieldCodes.CONTENT));
        vo.setAssigneeTeamId(longValue(custom.get(WorkOrderFieldCodes.TEAM)));
        vo.setAssigneeUserId(longValue(custom.get(WorkOrderFieldCodes.ASSIGNEE)));
        vo.setAssetId(longValue(custom.get(WorkOrderFieldCodes.EQUIPMENT)));
        vo.setSourceAlarmId(longValue(custom.get(WorkOrderFieldCodes.SOURCE_ALARM)));
        vo.setHandlingTime(text(custom, WorkOrderFieldCodes.HANDLE_TIME));
        vo.setPlannedStartTime(text(custom, WorkOrderFieldCodes.PLAN_START));
        vo.setPlannedFinishTime(text(custom, WorkOrderFieldCodes.PLAN_END));
        vo.setActualStartTime(text(custom, WorkOrderFieldCodes.ACTUAL_START));
        vo.setActualFinishTime(text(custom, WorkOrderFieldCodes.ACTUAL_FINISH));
        vo.setPhenomenon(text(custom, WorkOrderFieldCodes.FAULT_PHENOMENON));
        vo.setCause(text(custom, WorkOrderFieldCodes.CAUSE));
        vo.setRemedy(text(custom, WorkOrderFieldCodes.REMEDY));
        vo.setLaborHours(text(custom, WorkOrderFieldCodes.LABOR_HOURS));
        vo.setStandardSnapshotJson(WorkOrderStepChecks.snapshotArrayJson(custom.get(WorkOrderFieldCodes.STEP_CHECKS)));
        vo.setSteps(WorkOrderStepChecks.completedSteps(custom.get(WorkOrderFieldCodes.STEP_CHECKS)));
        Long repairId = longValue(custom.get(WorkOrderFieldCodes.REPAIR_REQUEST));
        vo.setBusinessKey(repairId == null ? "manual" : "repair:" + repairId);
        return vo;
    }

    private EntityRespVO requireEntity(Long id) {
        if (id == null || id <= 0) {
            throw new ServiceException(400, "工单无效");
        }
        EntityRespVO entity = entityService.get(id, CATALOG);
        if (entity == null) {
            throw new ServiceException(404, "工单不存在");
        }
        catalogBusinessEnablementGate.assertRecord(CATALOG, id);
        return entity;
    }

    private String domainOf(EntityRespVO entity) {
        String domain = text(entity.getBaseFields(), "domain");
        if (StringUtils.hasText(domain)) {
            return domain;
        }
        Long modelId = longValue(entity.getBaseFields() == null ? null : entity.getBaseFields().get("modelId"));
        if (modelId == null) {
            modelId = longValue(entity.getBaseFields() == null ? null : entity.getBaseFields().get("model_id"));
        }
        if (modelId == null) {
            throw new ServiceException(400, "这张工单还没有业务域");
        }
        ModelDO model = modelMapper.selectById(modelId);
        if (model == null || !StringUtils.hasText(model.getDomain())) {
            throw new ServiceException(400, "这张工单还没有业务域");
        }
        return model.getDomain();
    }

    private static String requireDomain(String domain) {
        String value = domain == null ? "" : domain.trim();
        if (!StringUtils.hasText(value)) {
            throw new ServiceException(400, "请选择业务域");
        }
        return value;
    }

    private static Map<String, Object> parseCustom(String raw) {
        if (!StringUtils.hasText(raw)) {
            return new LinkedHashMap<>();
        }
        JSONObject obj = JSONUtil.parseObj(raw);
        Map<String, Object> map = new LinkedHashMap<>();
        for (String key : obj.keySet()) {
            map.put(key, obj.get(key));
        }
        return map;
    }

    private static String text(Map<String, ?> map, String key) {
        if (map == null || key == null) {
            return null;
        }
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() || "null".equals(text) ? null : text;
    }

    private static Long longValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            long parsed = number.longValue();
            return parsed > 0 ? parsed : null;
        }
        if (value instanceof Map<?, ?> map) {
            return longValue(map.get("id"));
        }
        try {
            long parsed = Long.parseLong(String.valueOf(value).trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
