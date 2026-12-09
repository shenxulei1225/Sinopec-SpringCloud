package cn.cheers.x.emergency.command.service;

import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import com.alibaba.fastjson2.JSONArray;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.cheers.x.emergency.command.service.RecordFields.field;

/**
 * 把上报时限的判定写进应急事件。
 *
 * 管什么：按这起事件的等级，从预案已经写明的报告要求算出截止和提醒主题。到点仍未上报时写入超时。
 * 不管什么：不在步骤上另填分钟。不在打开详情时补写。不改事件阶段。
 * 禁止：预案没写时限就编一个截止；同一步的按时或超时再写第二条。
 */
@Service
@Slf4j
public class EmergencyReportReminderService {

    @Resource
    private DynamicRecordGateway records;

    /** 看这一条事件。写入失败只记日志，不推翻前面已经成功的步骤或上报。 */
    public void sync(Long eventId) {
        if (eventId == null || eventId <= 0) {
            return;
        }
        try {
            write(eventId);
        } catch (RuntimeException failure) {
            log.warn("上报时限 {} 未写下：{}", eventId, failure.getMessage());
        }
    }

    /** 后台扫描当前租户里预警和响应中的事件。没有登录人。 */
    public void syncOpenEvents() {
        for (EntityRespDTO event : records.listAll(EmergencyCommandFields.EVENT_CATALOG)) {
            if (event == null || event.getId() == null) {
                continue;
            }
            String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
            if (EmergencyCommandFields.STATUS_WARNING.equals(status)
                    || EmergencyCommandFields.STATUS_RESPONDING.equals(status)) {
                sync(event.getId());
            }
        }
    }

    /** 指挥页要显示的提醒。只读脉络里已经写下的截止和超时。 */
    public List<EmergencyReportClock.Alarm> present(EntityRespDTO event) {
        Object timeline = event == null ? null : field(event, EmergencyCommandFields.EVENT_TIMELINE);
        return EmergencyReportClock.alarms(EmergencyCommandRecords.read(timeline), LocalDateTime.now());
    }

    private void write(Long eventId) {
        EntityRespDTO event = records.get(eventId, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            return;
        }
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        if (!EmergencyCommandFields.STATUS_WARNING.equals(status)
                && !EmergencyCommandFields.STATUS_RESPONDING.equals(status)) {
            return;
        }
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        if (planId.isEmpty()) {
            return;
        }
        long planKey;
        try {
            planKey = Long.parseLong(planId);
        } catch (NumberFormatException ex) {
            return;
        }
        EntityRespDTO plan = records.get(planKey, EmergencyCommandFields.PLAN_CATALOG);
        if (plan == null) {
            return;
        }
        String level = text(field(event, EmergencyCommandFields.RESPONSE_LEVEL));
        boolean includeWarning = EmergencyCommandFields.STATUS_WARNING.equals(status)
                || EmergencyCommandFields.STATUS_RESPONDING.equals(status);
        JSONArray timeline = EmergencyCommandRecords.read(field(event, EmergencyCommandFields.EVENT_TIMELINE));
        Object reportFlow = field(plan, EmergencyCommandFields.INFORMATION_REPORT_FLOW);
        // 预案上有信息报送图时，只按图上每一条上报的时限。没有这张图，才读步骤和应急流程里的句子。
        List<EmergencyReportClock.Limit> limits = InformationReportFlow.configured(reportFlow)
                ? InformationReportFlow.limits(reportFlow, level, LocalDateTime.now(), timeline)
                : EmergencyReportClock.limits(
                        field(plan, EmergencyCommandFields.STEP_TREE),
                        field(plan, EmergencyCommandFields.WARNING_STEPS),
                        field(plan, EmergencyCommandFields.START_RULES),
                        field(plan, EmergencyCommandFields.RESPONSE_FLOW),
                        level,
                        includeWarning);
        List<EmergencyReportClock.Write> writes = EmergencyReportClock.decide(
                limits, timeline, LocalDateTime.now());
        for (EmergencyReportClock.Write write : writes) {
            Map<String, Object> inputs = new LinkedHashMap<>();
            inputs.put("level", write.level());
            inputs.put("nodeKey", write.nodeKey());
            inputs.put("metricName", write.metricName());
            inputs.put("limitMinutes", String.valueOf(write.limitMinutes()));
            inputs.put("anchor", write.anchor());
            inputs.put("deadline", write.deadline());
            inputs.put("subject", write.subject());
            records.runOperation(EmergencyCommandFields.EVENT_CATALOG, eventId, write.operation(), inputs);
        }
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
