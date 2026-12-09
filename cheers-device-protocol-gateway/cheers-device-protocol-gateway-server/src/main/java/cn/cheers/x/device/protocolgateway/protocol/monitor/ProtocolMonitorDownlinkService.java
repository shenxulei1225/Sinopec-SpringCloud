package cn.cheers.x.device.protocolgateway.protocol.monitor;

import cn.cheers.x.device.protocolgateway.api.dto.ProtocolMonitorDownlinkResultDTO;
import cn.cheers.x.device.protocolgateway.api.dto.ProtocolMonitorInstructionListDTO;
import cn.cheers.x.device.protocolgateway.api.mission.DeviceMissionPlan;
import cn.cheers.x.device.protocolgateway.api.mission.DispatchAction;
import cn.cheers.x.device.protocolgateway.api.opcode.TransportOpcode;
import cn.cheers.x.device.protocolgateway.api.protocol.ProtocolCodes;
import cn.cheers.x.device.protocolgateway.datacollection.CatalogLookup;
import cn.cheers.x.device.protocolgateway.datacollection.DeviceRegistrationLookup;
import cn.cheers.x.device.protocolgateway.datacollection.FieldDescriptionQualifier;
import cn.cheers.x.device.protocolgateway.datacollection.ProtocolInstructionCatalog;
import cn.cheers.x.device.protocolgateway.protocol.envelope.EnvelopeJsonCodec;
import cn.cheers.x.device.protocolgateway.protocol.exchange.RunningTaskExchangeRecorder;
import cn.cheers.x.device.protocolgateway.service.MissionDownlink;
import cn.cheers.x.device.protocolgateway.service.MissionTranslationService;
import cn.cheers.x.device.protocolgateway.transport.DeviceTransport;
import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.inspection.task.api.InspectionDeviceUplinkApi;
import cn.cheers.x.inspection.task.api.dto.PatrolGeneratedTaskActionDTO;
import cn.cheers.x.inspection.task.api.dto.PatrolGeneratedTaskDownlinkDTO;
import cn.cheers.x.inspection.task.api.dto.PatrolGeneratedTaskOptionDTO;
import cn.cheers.x.inspection.task.api.dto.TaskExchangeTranscriptReqDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 监控页模拟下发：按这台设备已登记的默认协议取出下发空包，经现有连接写出。
 * <p>负责：按设备登记的协议列出下发指令，读到就返回。巡检指令包写出生成时记下的那一份。启动、终止、取包、删包改用这台设备已生成执行记录的编号。启动包的模板编号默认用这条任务指令包上记下的编号；页面另填时写入这次下发包。其余指令只补空包里已有且还空着的设备编号、消息编号。定时上报再按页面选定的开关、频率和重复次数填写。频率和次数是否必填，读这条指令字段说明上的条件。启动推流只写请求里带来的推流地址。写出后立刻返回，不等同号答卷。答卷随后出现在这台的报文窗口。
 * <p>不负责：另开一条设备连接；在这里自己编包内序号。序号由指令翻译按动作清单从 0 递增，单独发出的指令也占一个号。字段说明不要求必填、这次没有值的项，写进下发说明。
 * <p>禁止：设备没登记默认协议时挑一份说明书；读指令列表时再查执行账；启动推流没带地址时再查执行账；任务指令再填协议样例编号；把执行记录编号写进启动包的模板编号；把大疆指令改从地面站连接发出；设备离线仍组包或调用巡检。
 */
@Service
public class ProtocolMonitorDownlinkService {

    /** 页面上设备离线时下发按钮停用，接口再拦一次，两处用同一句。 */
    static final String OFFLINE_NOTE = "这台设备离线，不能下发。";

    private final DeviceRegistrationLookup registrationLookup;
    private final ProtocolMonitorDownlinkCatalog catalog;
    private final EnvelopeJsonCodec envelopeJsonCodec;
    private final DeviceTransport deviceTransport;
    private final RunningTaskExchangeRecorder runningTaskExchangeRecorder;
    private final InspectionDeviceUplinkApi inspectionDeviceUplinkApi;
    private final MissionTranslationService missionTranslationService;
    private final ProtocolInstructionCatalog instructionCatalog;

    /** 测试不带说明书目录。条件必填这时不核。 */
    public ProtocolMonitorDownlinkService(
            DeviceRegistrationLookup registrationLookup,
            ProtocolMonitorDownlinkCatalog catalog,
            EnvelopeJsonCodec envelopeJsonCodec,
            DeviceTransport deviceTransport,
            RunningTaskExchangeRecorder runningTaskExchangeRecorder,
            InspectionDeviceUplinkApi inspectionDeviceUplinkApi,
            MissionTranslationService missionTranslationService) {
        this(
                registrationLookup,
                catalog,
                envelopeJsonCodec,
                deviceTransport,
                runningTaskExchangeRecorder,
                inspectionDeviceUplinkApi,
                missionTranslationService,
                null);
    }

    @Autowired
    public ProtocolMonitorDownlinkService(
            DeviceRegistrationLookup registrationLookup,
            ProtocolMonitorDownlinkCatalog catalog,
            EnvelopeJsonCodec envelopeJsonCodec,
            DeviceTransport deviceTransport,
            RunningTaskExchangeRecorder runningTaskExchangeRecorder,
            InspectionDeviceUplinkApi inspectionDeviceUplinkApi,
            MissionTranslationService missionTranslationService,
            ProtocolInstructionCatalog instructionCatalog) {
        this.registrationLookup = registrationLookup;
        this.catalog = catalog;
        this.envelopeJsonCodec = envelopeJsonCodec;
        this.deviceTransport = deviceTransport;
        this.runningTaskExchangeRecorder = runningTaskExchangeRecorder;
        this.inspectionDeviceUplinkApi = inspectionDeviceUplinkApi;
        this.missionTranslationService = missionTranslationService;
        this.instructionCatalog = instructionCatalog;
    }

    /**
     * 这台设备登记的协议，以及这份协议里的下发指令。
     * 读到就返回。不查执行账，也不附带推流地址。
     */
    public ProtocolMonitorInstructionListDTO list(String deviceId) {
        DeviceRegistrationLookup.Registration registration = registrationLookup.registrationOf(deviceId);
        if (!registration.ok()) {
            return new ProtocolMonitorInstructionListDTO("", "", registration.reason(), List.of());
        }
        return new ProtocolMonitorInstructionListDTO(
                registration.protocol(),
                ProtocolCodes.label(registration.protocol()),
                "",
                catalog.list(registration.protocol())
        );
    }

    public ProtocolMonitorDownlinkResultDTO send(String deviceId, int opcode) {
        return send(deviceId, opcode, null, null, null, null);
    }

    public ProtocolMonitorDownlinkResultDTO send(
            String deviceId, int opcode, Boolean enable, Integer frequency, Integer total) {
        return send(deviceId, opcode, enable, frequency, total, null);
    }

    public ProtocolMonitorDownlinkResultDTO send(
            String deviceId, int opcode, Boolean enable, Integer frequency, Integer total, String streamUrl) {
        return send(deviceId, opcode, enable, frequency, total, streamUrl, null, null);
    }

    /** 这台设备待执行和正在执行的已生成任务。巡检暂时读不到时返回空名单。 */
    public List<PatrolGeneratedTaskOptionDTO> tasks(String deviceId) {
        if (deviceId == null || deviceId.isBlank()) {
            return List.of();
        }
        try {
            CommonResult<List<PatrolGeneratedTaskOptionDTO>> loaded =
                    inspectionDeviceUplinkApi.generatedTasks(deviceId.trim());
            if (loaded == null || !loaded.isSuccess() || loaded.getData() == null) {
                return List.of();
            }
            return loaded.getData();
        } catch (RuntimeException ex) {
            return List.of();
        }
    }

    public ProtocolMonitorDownlinkResultDTO send(
            String deviceId,
            int opcode,
            Boolean enable,
            Integer frequency,
            Integer total,
            String streamUrl,
            Long executionRecordId) {
        return send(deviceId, opcode, enable, frequency, total, streamUrl, executionRecordId, null);
    }

    public ProtocolMonitorDownlinkResultDTO send(
            String deviceId,
            int opcode,
            Boolean enable,
            Integer frequency,
            Integer total,
            String streamUrl,
            Long executionRecordId,
            String templateId) {
        return send(deviceId, opcode, enable, frequency, total, streamUrl, executionRecordId, templateId, null);
    }

    public ProtocolMonitorDownlinkResultDTO send(
            String deviceId,
            int opcode,
            Boolean enable,
            Integer frequency,
            Integer total,
            String streamUrl,
            Long executionRecordId,
            String templateId,
            String taskId) {
        DeviceRegistrationLookup.Registration registration = registrationLookup.registrationOf(deviceId);
        if (!registration.ok()) {
            throw new IllegalArgumentException(registration.reason());
        }
        if (ProtocolCodes.isDjiCloud(registration.protocol())) {
            throw new IllegalArgumentException("这台走 MQTT 或航线文件，不能从地面站连接下发");
        }
        // 地面站设备离线就停在这里。后面的组包和巡检读取都不再做，避免失败被收成系统异常。
        String id = deviceId == null ? "" : deviceId.trim();
        if (!deviceTransport.isOnline(id)) {
            return new ProtocolMonitorDownlinkResultDTO(false, false, OFFLINE_NOTE, "");
        }
        String msgId = newMsgId();
        if (ProtocolMonitorGeneratedEnvelope.usesGeneratedTask(opcode)) {
            return sendGenerated(
                    deviceId.trim(), registration.protocol(), opcode, msgId, executionRecordId, templateId, taskId);
        }
        ProtocolMonitorDownlinkCatalog.Prepared instruction = catalog.require(registration.protocol(), opcode);
        Map<String, Object> packet = ProtocolMonitorDownlinkFiller.fillIdentity(
                instruction.outbound(),
                deviceId == null ? "" : deviceId.trim(),
                msgId
        );
        if (opcode == TransportOpcode.SWITCH_TIMED_REPORT.code()) {
            if (enable == null) {
                throw new IllegalArgumentException("启动或关闭定时上报要指定开关");
            }
            ProtocolMonitorDownlinkFiller.applyReportSwitch(packet, enable, frequency, total);
        }
        if (opcode == TransportOpcode.STREAM_START.code()) {
            ProtocolMonitorDownlinkFiller.applyStreamAddress(packet, streamUrl);
        }
        rejectConditionalRequired(registration.protocol(), opcode, packet);
        Object writtenMsgId = packet.get("msgId");
        if (!(writtenMsgId instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("这条指令空包没有消息编号，无法下发");
        }
        String payloadJson = envelopeJsonCodec.encodeObject(packet);
        boolean timedReport = opcode == TransportOpcode.SWITCH_TIMED_REPORT.code();
        // 页面已经选定一条执行时，单独下发的指令也记到这条。没选定就不猜是哪一条。
        Long recordForTranscript = executionRecordId != null && executionRecordId > 0L
                ? executionRecordId
                : null;
        if (recordForTranscript != null) {
            runningTaskExchangeRecorder.remember(id, String.valueOf(writtenMsgId), recordForTranscript);
        }
        ProtocolMonitorDownlinkResultDTO sent = writeWithoutWaiting(id, payloadJson, recordForTranscript);
        if (!sent.written()) {
            if (recordForTranscript != null) {
                runningTaskExchangeRecorder.forget(id, String.valueOf(writtenMsgId));
            }
            return sent;
        }
        if (timedReport && executionRecordId != null && executionRecordId > 0L) {
            if (Boolean.TRUE.equals(enable)) {
                runningTaskExchangeRecorder.bindTimedStatus(id, executionRecordId);
            } else {
                runningTaskExchangeRecorder.clearTimedStatus(id);
            }
        }
        if (opcode == TransportOpcode.STREAM_START.code()) {
            return new ProtocolMonitorDownlinkResultDTO(
                    sent.written(),
                    sent.businessSuccess(),
                    sent.note() + "推流地址是「" + ProtocolMonitorDownlinkFiller.writtenAddress(packet) + "」。",
                    sent.payloadJson());
        }
        if (opcode != TransportOpcode.SWITCH_TIMED_REPORT.code()) {
            return sent;
        }
        String times = countText(packet.get("total"));
        String detail = Boolean.TRUE.equals(enable)
                ? "这次是启动定时上报，每 " + packet.get("frequency") + " 秒一次，" + times + "。"
                : "这次是关闭定时上报。";
        return new ProtocolMonitorDownlinkResultDTO(
                sent.written(), sent.businessSuccess(), sent.note() + detail, sent.payloadJson());
    }

    /**
     * 巡检指令包用生成时记下的正文。没有记下时才按动作清单重译。
     * 启动、终止、取包、删包的任务编号来自这台设备已生成的执行记录。
     * 模板编号先用手填的。没手填时用指令包上记下的。启动和删包两边都没有就拒绝。
     * 终止任务的任务编号先用手填的。没手填时用执行记录编号。
     */
    private ProtocolMonitorDownlinkResultDTO sendGenerated(
            String deviceId,
            String protocol,
            int opcode,
            String msgId,
            Long executionRecordId,
            String templateId,
            String taskId) {
        PatrolGeneratedTaskDownlinkDTO task = requireGeneratedTask(deviceId, executionRecordId);
        if (task.getProtocolVersion() != null && !task.getProtocolVersion().equals(protocol)) {
            throw new IllegalArgumentException("这条执行记录的对接协议和这台设备登记的协议不一致");
        }
        String recordId = String.valueOf(task.getExecutionRecordId());
        String chosenTemplateId = chosenTemplateId(templateId, task.getCommandTemplateId());
        List<String> notices = List.of();
        String payloadJson;
        boolean storedPackage = false;
        if (opcode == TransportOpcode.COMMAND_SEND.code()) {
            String packages = task.getCommandPackagesJson();
            String packageTemplateId = chosenTemplateId == null ? recordId : chosenTemplateId;
            if (packages != null && !packages.isBlank()) {
                storedPackage = true;
                payloadJson = ProtocolMonitorGeneratedEnvelope.commandSend(
                        envelopeJsonCodec, msgId, deviceId, packageTemplateId, packages);
            } else {
                MissionDownlink downlink = missionTranslationService.translate(
                        planOf(deviceId, protocol, recordId, task), false);
                notices = downlink.notices();
                payloadJson = ProtocolMonitorGeneratedEnvelope.commandSend(
                        envelopeJsonCodec,
                        msgId,
                        deviceId,
                        packageTemplateId,
                        ProtocolMonitorGeneratedEnvelope.packagesJson(envelopeJsonCodec, downlink));
            }
        } else {
            payloadJson = payloadForGenerated(
                    deviceId, protocol, opcode, msgId, recordId, chosenTemplateId, taskId, task);
        }
        runningTaskExchangeRecorder.remember(deviceId, msgId, task.getExecutionRecordId());
        ProtocolMonitorDownlinkResultDTO sent = writeWithoutWaiting(
                deviceId, payloadJson, task.getExecutionRecordId());
        if (!sent.written()) {
            runningTaskExchangeRecorder.forget(deviceId, msgId);
        }
        String name = task.getRecordName() == null ? recordId : task.getRecordName();
        String note = sent.note() + "。任务记录是「" + name + "」";
        if (storedPackage) {
            note = note + "。写出的是生成时记下的指令包";
        }
        if (!notices.isEmpty()) {
            note = note + "。" + String.join("。", notices);
        }
        return new ProtocolMonitorDownlinkResultDTO(
                sent.written(),
                sent.businessSuccess(),
                note,
                sent.payloadJson());
    }

    private PatrolGeneratedTaskDownlinkDTO requireGeneratedTask(String deviceId, Long executionRecordId) {
        CommonResult<PatrolGeneratedTaskDownlinkDTO> loaded = executionRecordId == null
                ? inspectionDeviceUplinkApi.generatedTask(deviceId)
                : inspectionDeviceUplinkApi.generatedTaskRecord(deviceId, executionRecordId);
        if (loaded == null || !loaded.isSuccess() || loaded.getData() == null
                || loaded.getData().getExecutionRecordId() == null) {
            throw new IllegalArgumentException(
                    loaded != null && loaded.getMsg() != null && !loaded.getMsg().isBlank()
                            ? loaded.getMsg()
                            : "读不到这台设备已生成的任务");
        }
        return loaded.getData();
    }

    private String payloadForGenerated(
            String deviceId,
            String protocol,
            int opcode,
            String msgId,
            String recordId,
            String chosenTemplateId,
            String typedTaskId,
            PatrolGeneratedTaskDownlinkDTO task
    ) {
        if (opcode == TransportOpcode.STARTUP_EXECUTE.code()) {
            if (task.getExecutionTimeEpochSeconds() == null) {
                throw new IllegalArgumentException("这条执行记录没有计划时刻");
            }
            if (chosenTemplateId == null) {
                throw new IllegalArgumentException("这条任务的指令包里没有模板编号");
            }
            return ProtocolMonitorGeneratedEnvelope.startup(
                    envelopeJsonCodec,
                    msgId,
                    deviceId,
                    recordId,
                    chosenTemplateId,
                    task.getExecutionTimeEpochSeconds());
        }
        if (opcode == TransportOpcode.TASK_STOP.code()) {
            String writtenTaskId = typedTaskId == null || typedTaskId.isBlank() ? recordId : typedTaskId.trim();
            return ProtocolMonitorGeneratedEnvelope.stop(envelopeJsonCodec, msgId, deviceId, writtenTaskId);
        }
        if (opcode == TransportOpcode.DELETE_COMMAND_PACKAGE.code()) {
            if (chosenTemplateId == null) {
                throw new IllegalArgumentException("这条任务的指令包里没有模板编号");
            }
            return ProtocolMonitorGeneratedEnvelope.deletePackage(
                    envelopeJsonCodec, msgId, deviceId, chosenTemplateId);
        }
        ProtocolMonitorDownlinkCatalog.Prepared instruction = catalog.require(protocol, opcode);
        Map<String, Object> packet = ProtocolMonitorGeneratedEnvelope.withRecordId(
                ProtocolMonitorDownlinkFiller.fillIdentity(instruction.outbound(), deviceId, msgId),
                recordId,
                chosenTemplateId);
        return envelopeJsonCodec.encodeObject(packet);
    }

    /** 手填优先。没手填时用指令包上的模板编号。两边都空就返回空，调用方再决定拒绝还是改用执行记录编号。 */
    private static String chosenTemplateId(String typed, String fromPackage) {
        if (typed != null && !typed.isBlank()) {
            return typed.trim();
        }
        if (fromPackage != null && !fromPackage.isBlank()) {
            return fromPackage.trim();
        }
        return null;
    }

    private static DeviceMissionPlan planOf(
            String deviceId, String protocol, String recordId, PatrolGeneratedTaskDownlinkDTO task) {
        List<DispatchAction> actions = new ArrayList<>();
        if (task.getActions() != null) {
            for (PatrolGeneratedTaskActionDTO action : task.getActions()) {
                actions.add(new DispatchAction(action.getActionId(), action.getParams(), action.getActionCode()));
            }
        }
        return new DeviceMissionPlan(
                protocol,
                deviceId,
                recordId,
                recordId,
                actions,
                task.getExecutorEquipmentId(),
                null,
                task.getMediaStreamUrl());
    }

    /**
     * 写到设备连接上就返回。不等同号答卷，也不在这条请求里等巡检把往来记完。
     * 答卷由收包路径抄进报文窗口。
     */
    private ProtocolMonitorDownlinkResultDTO writeWithoutWaiting(
            String deviceId, String payloadJson, Long executionRecordId) {
        boolean written = deviceTransport.sendText(deviceId, payloadJson);
        if (!written) {
            return new ProtocolMonitorDownlinkResultDTO(false, false, "设备当前未连接", payloadJson);
        }
        runningTaskExchangeRecorder.enqueue(
                deviceId, TaskExchangeTranscriptReqDTO.OUTBOUND, payloadJson, executionRecordId);
        return new ProtocolMonitorDownlinkResultDTO(true, false, "已提交下发，可以继续发下一条。设备答卷在左侧报文里看。", payloadJson);
    }

    private static String countText(Object total) {
        if (total instanceof Number number && number.intValue() == -1) {
            return "不限次数";
        }
        return "共 " + total + " 次";
    }

    /**
     * 字段说明上写了条件必填时，对照这份已经填好的包。条件没对上，空着可以发。对上了还空着，就停。
     * 没有说明书目录，或这份协议对不上这一条，不在这里另拦。
     */
    private void rejectConditionalRequired(String protocol, int opcode, Map<String, Object> packet) {
        if (instructionCatalog == null) {
            return;
        }
        CatalogLookup lookup = instructionCatalog.findVolume(
                opcode, protocol, ProtocolInstructionCatalog.VOLUME_OUTBOUND);
        if (lookup == null || !lookup.ok()) {
            return;
        }
        List<String> errors = FieldDescriptionQualifier.conditionalRequiredErrors(packet, lookup.rows());
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(errors.get(0));
        }
    }

    private static String newMsgId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
