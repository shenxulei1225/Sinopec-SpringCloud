package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyGroupPlanStepsReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyStockConfirmReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyStockIssueReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyStockSlipRespVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import com.alibaba.fastjson2.JSONArray;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.cheers.x.emergency.command.service.RecordFields.field;

/**
 * 响应步骤上的出入库。
 *
 * <p>管什么：这一步已经挂了出入库时，写出库单和装车确认。装车确认通过后扣这件资源的可用数量。
 * 集团只更新预案步骤正文时，不碰本地挂载。
 * <p>不管什么：不改步骤说明，不在预案正文里写出入库。
 * 出库和装车确认写成功后，通知这一起事件。低于安全库存时，这条通知里带上那句提示。
 * <p>禁止：这一步没挂模块时写出库单。标签不一致时改数量。
 */
@Service
public class StockInoutService {

    @Resource
    private DynamicRecordGateway records;
    @Resource
    private EmergencyActionPublisher emergencyActions;

    /** 这份预案上挂了出入库的步骤编号。预案还没读到时是空列表。 */
    public List<String> hungNodeKeys(EntityRespDTO plan) {
        return hungNodeKeys(plan, StockInoutRules.MODULE);
    }

    /** 这份预案上挂了指定模块的步骤编号。 */
    public List<String> hungNodeKeys(EntityRespDTO plan, String moduleCode) {
        if (plan == null) {
            return List.of();
        }
        return StockInoutRules.nodeKeys(field(plan, StockInoutRules.LOCAL_MODULES), moduleCode);
    }

    /** 这一次事件上的出库单。还没有时是空列表。 */
    public List<EmergencyStockSlipRespVO> slips(EntityRespDTO event) {
        List<EmergencyStockSlipRespVO> rows = new ArrayList<>();
        if (event == null) {
            return rows;
        }
        JSONArray slips = StockInoutRules.asArray(field(event, StockInoutRules.SLIPS));
        for (int i = 0; i < slips.size(); i++) {
            if (slips.getJSONObject(i) == null) {
                continue;
            }
            EmergencyStockSlipRespVO row = new EmergencyStockSlipRespVO();
            row.setRecordId(text(slips.getJSONObject(i).get("recordId")));
            row.setLevel(text(slips.getJSONObject(i).get("level")));
            row.setNodeKey(text(slips.getJSONObject(i).get("nodeKey")));
            row.setResourceId(text(slips.getJSONObject(i).get("resourceId")));
            row.setQuantity(text(slips.getJSONObject(i).get("quantity")));
            row.setTagCode(text(slips.getJSONObject(i).get("tagCode")));
            row.setStatus(text(slips.getJSONObject(i).get("status")));
            rows.add(row);
        }
        return rows;
    }

    /**
     * 写出库单，状态为待装车。不改可用数量。
     * 预警、待研判、结案、这一步没挂出入库、或数量超过现存时拒绝。响应中和后期处置都能出库。
     */
    public void issue(EmergencyStockIssueReqVO req) {
        OpenStep open = openStep(req.getEventId(), req.getLevel(), req.getNodeKey());
        EntityRespDTO resource = requireResource(req.getResourceId());
        BigDecimal available = decimal(field(resource, EmergencyCommandFields.RESOURCE_AVAILABLE), "这件资源没有可用数量");
        JSONArray slips;
        try {
            slips = StockInoutRules.issue(
                    field(open.event(), StockInoutRules.SLIPS),
                    req.getLevel().trim(),
                    req.getNodeKey().trim(),
                    String.valueOf(resource.getId()),
                    available,
                    new BigDecimal(req.getQuantity().trim()),
                    req.getTagCode());
        } catch (IllegalArgumentException ex) {
            throw new ServiceException(400, ex.getMessage() == null ? "出库没有写成" : ex.getMessage());
        }
        Map<String, Object> custom = new LinkedHashMap<>();
        custom.put(StockInoutRules.SLIPS, slips);
        records.update(open.event().getId(), EmergencyCommandFields.EVENT_CATALOG, null, custom, Map.of());
        Map<String, Object> notice = new LinkedHashMap<>();
        notice.put("level", req.getLevel().trim());
        notice.put("nodeKey", req.getNodeKey().trim());
        notice.put("resourceId", String.valueOf(resource.getId()));
        emergencyActions.publish(open.event().getId(), "stock_issue", notice);
    }

    /**
     * 装车确认。标签和出库单不一致时不改单据，也不改数量。
     * 通过后同一方法里先改可用数量，再把单据写成已装车确认。
     * 可用数量低于安全库存时，返回这句提示。安全库存空着时不提示。
     */
    public String confirm(EmergencyStockConfirmReqVO req) {
        OpenStep open = openStep(req.getEventId(), req.getLevel(), req.getNodeKey());
        JSONArray current = StockInoutRules.asArray(field(open.event(), StockInoutRules.SLIPS));
        String resourceId = resourceIdOf(current, req.getRecordId());
        EntityRespDTO resource = requireResource(resourceId);
        BigDecimal available = decimal(field(resource, EmergencyCommandFields.RESOURCE_AVAILABLE), "这件资源没有可用数量");
        BigDecimal safety = optionalDecimal(field(resource, "safety_stock"));
        StockInoutRules.Confirm confirmed;
        try {
            confirmed = StockInoutRules.confirm(
                    current,
                    req.getLevel().trim(),
                    req.getNodeKey().trim(),
                    req.getRecordId().trim(),
                    req.getTagCode(),
                    available,
                    safety);
        } catch (IllegalArgumentException ex) {
            throw new ServiceException(400, ex.getMessage());
        }
        Map<String, Object> resourceFields = new LinkedHashMap<>();
        resourceFields.put(EmergencyCommandFields.RESOURCE_AVAILABLE, confirmed.available());
        records.update(resource.getId(), EmergencyCommandFields.RESOURCE_CATALOG, null, resourceFields, Map.of());
        Map<String, Object> eventFields = new LinkedHashMap<>();
        eventFields.put(StockInoutRules.SLIPS, confirmed.slips());
        records.update(open.event().getId(), EmergencyCommandFields.EVENT_CATALOG, null, eventFields, Map.of());
        Map<String, Object> notice = new LinkedHashMap<>();
        notice.put("level", req.getLevel().trim());
        notice.put("nodeKey", req.getNodeKey().trim());
        notice.put("resourceId", resourceId);
        if (confirmed.belowSafetyStock()) {
            notice.put("alarmText", "库存已低于安全库存");
        }
        emergencyActions.publish(open.event().getId(), "stock_confirm", notice);
        return confirmed.belowSafetyStock() ? "库存已低于安全库存" : "";
    }

    /**
     * 集团读入预案步骤正文。只改步骤树和预警步骤。
     * 本地挂载不在这次写入里，原值留在预案上。
     */
    public void replaceGroupSteps(EmergencyGroupPlanStepsReqVO req) {
        long planId = parseId(req.getPlanId(), "预案不存在");
        EntityRespDTO plan = records.get(planId, EmergencyCommandFields.PLAN_CATALOG);
        if (plan == null) {
            throw new ServiceException(400, "预案不存在");
        }
        Map<String, Object> custom = new LinkedHashMap<>();
        custom.put(EmergencyCommandFields.STEP_TREE, req.getStepTree());
        if (req.getWarningSteps() != null) {
            custom.put(EmergencyCommandFields.WARNING_STEPS, req.getWarningSteps());
        }
        records.update(plan.getId(), EmergencyCommandFields.PLAN_CATALOG, null, custom, Map.of());
    }

    private OpenStep openStep(String eventId, String level, String nodeKey) {
        long id = parseId(eventId, "事件不存在");
        EntityRespDTO event = records.get(id, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            throw new ServiceException(400, "事件不存在");
        }
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        if (!EmergencyCommandFields.STATUS_RESPONDING.equals(status)
                && !EmergencyCommandFields.STATUS_AFTERMATH.equals(status)) {
            throw new ServiceException(400, "事件还不是响应中");
        }
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        EntityRespDTO plan = records.get(parseId(planId, "这起事件还没有选定预案"), EmergencyCommandFields.PLAN_CATALOG);
        if (plan == null) {
            throw new ServiceException(400, "预案不存在");
        }
        if (!StockInoutRules.stepHasModule(field(plan, StockInoutRules.LOCAL_MODULES), nodeKey.trim())) {
            throw new ServiceException(400, "这一步没有挂出入库");
        }
        boolean found = EmergencyCommandSteps.present(
                field(plan, EmergencyCommandFields.STEP_TREE),
                field(plan, EmergencyCommandFields.WARNING_STEPS),
                null).stream().anyMatch(stage -> level.trim().equals(stage.level())
                && stage.nodes().stream().anyMatch(node -> nodeKey.trim().equals(node.nodeKey())));
        if (!found) {
            throw new ServiceException(400, "步骤不存在");
        }
        return new OpenStep(event);
    }

    private EntityRespDTO requireResource(String resourceId) {
        EntityRespDTO resource = records.get(parseId(resourceId, "资源不存在"), EmergencyCommandFields.RESOURCE_CATALOG);
        if (resource == null) {
            throw new ServiceException(400, "资源不存在");
        }
        return resource;
    }

    private static String resourceIdOf(JSONArray slips, String recordId) {
        for (int i = 0; i < slips.size(); i++) {
            if (slips.getJSONObject(i) == null) {
                continue;
            }
            if (recordId.trim().equals(text(slips.getJSONObject(i).get("recordId")))) {
                String resourceId = text(slips.getJSONObject(i).get("resourceId"));
                if (!resourceId.isEmpty()) {
                    return resourceId;
                }
            }
        }
        throw new ServiceException(400, "没有这张出库单");
    }

    private static BigDecimal decimal(Object raw, String missing) {
        BigDecimal value = optionalDecimal(raw);
        if (value == null) {
            throw new ServiceException(400, missing);
        }
        return value;
    }

    private static BigDecimal optionalDecimal(Object raw) {
        String text = text(raw);
        if (!StringUtils.hasText(text)) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException ex) {
            throw new ServiceException(400, "数量不是数字");
        }
    }

    private static long parseId(String raw, String message) {
        try {
            long id = Long.parseLong(text(raw));
            if (id <= 0) {
                throw new ServiceException(400, message);
            }
            return id;
        } catch (NumberFormatException ex) {
            throw new ServiceException(400, message);
        }
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private record OpenStep(EntityRespDTO event) {
    }
}
