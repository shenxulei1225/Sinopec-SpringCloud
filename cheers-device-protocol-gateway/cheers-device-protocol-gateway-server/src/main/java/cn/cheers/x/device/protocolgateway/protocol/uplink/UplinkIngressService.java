package cn.cheers.x.device.protocolgateway.protocol.uplink;

import cn.cheers.x.device.protocolgateway.api.datacollection.CollectionSample;
import cn.cheers.x.device.protocolgateway.api.dto.DeviceUplinkEventDTO;
import cn.cheers.x.device.protocolgateway.api.opcode.InstructionExchangeCatalog;
import cn.cheers.x.device.protocolgateway.api.opcode.InstructionExchangeMode;
import cn.cheers.x.device.protocolgateway.api.opcode.TransportOpcode;
import cn.cheers.x.device.protocolgateway.datacollection.CollectionQualifyService;
import cn.cheers.x.device.protocolgateway.protocol.envelope.EnvelopeJsonCodec;
import cn.cheers.x.device.protocolgateway.protocol.exchange.RunningTaskExchangeRecorder;
import cn.cheers.x.inspection.task.api.dto.TaskExchangeTranscriptReqDTO;
import cn.cheers.x.device.protocolgateway.protocol.monitor.ProtocolMonitorHub;
import cn.cheers.x.device.protocolgateway.transport.DeviceTransport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 通信层收包入口：按固定顺序处理心跳、回执、同步答卷、其余上报。
 * <p>负责：地面站心跳回一包，立刻回执、完成正在等的同号答卷、把收成标准事件的上报送进总线；进监控窗口复制上报原文。回执只把已下发事件标成设备已接收。定时状态记到打开周期状态的那条执行。轨迹由巡检按标准事件记点。
 * <p>地面站发来的 {@code 500105} 按原包回一包：操作码仍是 500105，时间改成平台当前的毫秒时间戳。同一个消息编号只回一次。对端把回包再发来时不再回。平台自己下发的心跳仍由写出路径负责。
 * <p>不负责：填协议空包、读巡检库、判断巡检步骤成败、监控页展示、猜通道、按字段说明做合格核对、在这条线程上写执行账。
 * <p>禁止：在本方法里 HTTP / 写库；把回执当成业务成功；通道空了默认成巡检；把原文当业务主契约。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UplinkIngressService {

    /** 已回心跳保留两分钟。超时后同一消息编号可以再回，避免表一直变大。 */
    private static final long HEARTBEAT_REPLY_KEEP_MS = 120_000L;
    private static final int HEARTBEAT_REPLY_LIMIT = 4096;

    private final EnvelopeJsonCodec envelopeJsonCodec;
    private final DeviceTransport deviceTransport;
    private final SyncReplyWaiter syncReplyWaiter;
    private final UplinkEventPublisher uplinkEventPublisher;
    private final ProtocolMonitorHub protocolMonitorHub;
    private final CollectionQualifyService collectionQualifyService;
    private final RunningTaskExchangeRecorder runningTaskExchangeRecorder;
    private final GroundStationLiveStatusStore groundStationLiveStatusStore;
    /** 这一台、这一个消息编号已经回过心跳。对端把回包再发来时不再回。 */
    private final ConcurrentMap<String, Long> heartbeatRepliedAt = new ConcurrentHashMap<>();

    /**
     * 处理设备发来的一包。通道由接入口传入，本方法不猜。
     * 缺通道或缺操作码则暴露错误并结束，不猜成巡检、心跳或回执。
     */
    public void handle(String channelCode, String deviceId, String payloadJson) {
        if (channelCode == null || channelCode.isBlank()) {
            log.error("[device-protocol] 收包缺少接入通道，不往下走 deviceId={}", deviceId);
            return;
        }
        protocolMonitorHub.copyInbound(deviceId, payloadJson);
        final int opcode;
        final String msgId;
        try {
            opcode = envelopeJsonCodec.readOpcode(payloadJson);
            msgId = envelopeJsonCodec.readMsgId(payloadJson);
        } catch (IllegalArgumentException ex) {
            runningTaskExchangeRecorder.enqueue(deviceId, TaskExchangeTranscriptReqDTO.INBOUND, payloadJson);
            log.error("[device-protocol] 收包无法解析 opcode deviceId={} payload={}", deviceId, payloadJson);
            return;
        }
        Long linked = opcode == TransportOpcode.ACK.code()
                ? runningTaskExchangeRecorder.peek(deviceId, msgId)
                : runningTaskExchangeRecorder.linked(deviceId, msgId);
        if ((linked == null || linked <= 0L) && opcode == TransportOpcode.TIMED_DEVICE_STATUS.code()) {
            linked = runningTaskExchangeRecorder.timedStatusRecord(deviceId);
        }
        if (linked == null || linked <= 0L) {
            linked = null;
        }
        groundStationLiveStatusStore.remember(deviceId, opcode, payloadJson);
        InstructionExchangeMode mode = InstructionExchangeCatalog.modeOf(opcode);
        if (mode == InstructionExchangeMode.HEARTBEAT) {
            replyHeartbeat(deviceId, msgId, payloadJson);
            return;
        }
        if (linked == null) {
            runningTaskExchangeRecorder.enqueue(deviceId, TaskExchangeTranscriptReqDTO.INBOUND, payloadJson);
        } else {
            runningTaskExchangeRecorder.enqueue(
                    deviceId, TaskExchangeTranscriptReqDTO.INBOUND, payloadJson, linked);
        }
        if (mode == InstructionExchangeMode.ACK) {
            log.debug("[device-protocol] 收到回执 deviceId={} msgId={}", deviceId, msgId);
            return;
        }
        ackReceived(deviceId, msgId, opcode);
        if (mode == InstructionExchangeMode.SYNC_WAIT_RESULT
                && syncReplyWaiter.completeIfPending(deviceId, msgId, opcode, payloadJson)) {
            log.debug("[device-protocol] 同步答卷已对上 deviceId={} msgId={} opcode={}", deviceId, msgId, opcode);
            publishIfStandardEvent(channelCode, deviceId, opcode, msgId, payloadJson, linked);
            return;
        }
        publishIfStandardEvent(channelCode, deviceId, opcode, msgId, payloadJson, linked);
    }

    /**
     * 同步答卷已经解开下发等待。转成了标准事件才再送进总线，操作码答卷仍只留给等待方。
     */
    private void publishIfStandardEvent(
            String channelCode, String deviceId, int opcode, String msgId, String payloadJson, Long linked) {
        CollectionSample sample = collectionQualifyService.fromStructuredUplink(
                channelCode, deviceId, opcode, msgId, payloadJson, System.currentTimeMillis());
        if (!isStandardEvent(sample.messageKind())) {
            log.error("[device-protocol] 上报没有收成标准事件，不交给巡检 deviceId={} opcode={}", deviceId, opcode);
            return;
        }
        if (sample.executionRecordId() == null && linked != null && linked > 0L) {
            sample = sample.withExecutionRecordId(linked);
        }
        uplinkEventPublisher.publish(DeviceUplinkEventDTO.of(sample));
    }

    private static boolean isStandardEvent(String messageKind) {
        if (messageKind == null || messageKind.isBlank()) {
            return false;
        }
        for (int i = 0; i < messageKind.length(); i++) {
            if (!Character.isDigit(messageKind.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 地面站用心跳判断连接还在不在。平台按原包回一包，时间用毫秒，这一条连接才算健康。
     * 同一个消息编号只回一次。写出失败时清掉记号，下一次同一编号还可以再回。
     */
    private void replyHeartbeat(String deviceId, String msgId, String payloadJson) {
        if (!claimHeartbeatReply(deviceId, msgId)) {
            log.debug("[device-protocol] 这一包心跳已经回过 deviceId={} msgId={}", deviceId, msgId);
            return;
        }
        String reply = envelopeJsonCodec.encodeHeartbeatReply(payloadJson, System.currentTimeMillis());
        if (!deviceTransport.sendText(deviceId, reply)) {
            forgetHeartbeatReply(deviceId, msgId);
            log.warn("[device-protocol] 心跳回包写出失败 deviceId={} msgId={}", deviceId, msgId);
        }
    }

    private boolean claimHeartbeatReply(String deviceId, String msgId) {
        if (msgId == null || msgId.isBlank()) {
            return true;
        }
        long now = System.currentTimeMillis();
        if (heartbeatRepliedAt.putIfAbsent(heartbeatKey(deviceId, msgId), now) != null) {
            return false;
        }
        if (heartbeatRepliedAt.size() > HEARTBEAT_REPLY_LIMIT) {
            long cutoff = now - HEARTBEAT_REPLY_KEEP_MS;
            heartbeatRepliedAt.entrySet().removeIf(entry -> entry.getValue() < cutoff);
        }
        return true;
    }

    private void forgetHeartbeatReply(String deviceId, String msgId) {
        if (msgId == null || msgId.isBlank()) {
            return;
        }
        heartbeatRepliedAt.remove(heartbeatKey(deviceId, msgId));
    }

    private static String heartbeatKey(String deviceId, String msgId) {
        return deviceId + "\0" + msgId;
    }

    private void ackReceived(String deviceId, String msgId, int opcode) {
        String ack = envelopeJsonCodec.encodeAck(msgId, opcode, nowEpochSeconds());
        boolean sent = deviceTransport.sendText(deviceId, ack);
        if (!sent) {
            log.warn("[device-protocol] 回执写出失败 deviceId={} msgId={} opcode={}", deviceId, msgId, opcode);
        }
    }

    private static long nowEpochSeconds() {
        return System.currentTimeMillis() / 1000L;
    }
}
