package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandMoveFlowReqVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

import static cn.cheers.x.emergency.command.service.RecordFields.field;

/**
 * 把这起事件在流程图上停住的框记下来。
 *
 * 管什么：核对框在预案图上，然后交给「记下流程位置」写入事件。
 * 不管什么：不改事件阶段。走到需要改阶段的框时，由指挥页先走原来的阶段确认。
 * 禁止：直接改事件字段。图上没有的框不记。
 */
@Service
public class EmergencyCommandFlowService {

    private static final String OP_SET_FLOW_NODE = "set_flow_node";

    @Resource
    private DynamicRecordGateway records;

    /**
     * 记下当前停住的框。阶段不变。
     *
     * @throws ServiceException 事件不存在、还没选定预案、图上没有这个框或这一项
     */
    public void move(EmergencyCommandMoveFlowReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        if (!StringUtils.hasText(planId)) {
            throw new ServiceException(400, "请先选定预案");
        }
        EntityRespDTO plan = records.get(parseId(planId), EmergencyCommandFields.PLAN_CATALOG);
        if (plan == null) {
            throw new ServiceException(400, "预案不存在");
        }
        String label = EmergencyCommandFlow.timelineText(
                field(plan, EmergencyCommandFields.RESPONSE_FLOW), reqVO.getNodeId(), reqVO.getLabel());
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("flowNodeId", reqVO.getNodeId().trim());
        inputs.put("nodeLabel", label);
        records.runOperation(EmergencyCommandFields.EVENT_CATALOG, event.getId(), OP_SET_FLOW_NODE, inputs);
    }

    private EntityRespDTO requireEvent(String eventId) {
        Long id = parseId(eventId);
        records.assertVisible(EmergencyCommandFields.EVENT_CATALOG, id);
        EntityRespDTO event = records.get(id, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            throw new ServiceException(404, "应急事件不存在");
        }
        return event;
    }

    private static Long parseId(String raw) {
        try {
            return Long.valueOf(text(raw));
        } catch (NumberFormatException ex) {
            throw new ServiceException(400, "编号不正确");
        }
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
