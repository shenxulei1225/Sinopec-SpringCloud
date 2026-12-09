package cn.cheers.x.system.service.notify;

import cn.cheers.x.system.api.notify.dto.NoticeDispatchRespDTO;
import cn.cheers.x.system.api.notify.dto.NoticeRecipientDTO;
import cn.cheers.x.system.dal.dataobject.notify.NoticeRouteDO;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 按已经读出的配置发送。没有配置行时，每位收件人都记为没发出。
 * 不另选站内信。一种方式失败，不影响同一位的其他方式，也不影响其他收件人。
 */
final class NoticeDispatcher {

    static final String NOT_CONFIGURED = "这个业务还没有配置通知方式";

    private NoticeDispatcher() {
    }

    static List<NoticeDispatchRespDTO> dispatch(
            List<NoticeRouteDO> routes,
            List<NoticeRecipientDTO> recipients,
            Map<String, NoticeChannelSender> senders) {
        List<NoticeDispatchRespDTO> results = new ArrayList<>();
        if (recipients == null || recipients.isEmpty()) {
            return results;
        }
        if (routes == null || routes.isEmpty()) {
            for (NoticeRecipientDTO recipient : recipients) {
                results.add(unsent(recipient == null ? null : recipient.getUserId(), "", NOT_CONFIGURED));
            }
            return results;
        }
        Map<String, NoticeChannelSender> byChannel = senders == null ? Map.of() : senders;
        for (NoticeRecipientDTO recipient : recipients) {
            Long userId = recipient == null ? null : recipient.getUserId();
            if (userId == null) {
                results.add(unsent(null, "", "没有收件人"));
                continue;
            }
            Map<String, Object> params = recipient.getTemplateParams() == null
                    ? new LinkedHashMap<>()
                    : recipient.getTemplateParams();
            for (NoticeRouteDO route : routes) {
                results.add(sendOne(byChannel, route, userId, params));
            }
        }
        return results;
    }

    private static NoticeDispatchRespDTO sendOne(
            Map<String, NoticeChannelSender> senders,
            NoticeRouteDO route,
            Long userId,
            Map<String, Object> params) {
        String channel = route.getChannel() == null ? "" : route.getChannel();
        NoticeChannelSender sender = senders.get(channel);
        if (sender == null) {
            return unsent(userId, channel, "通知方式还没有接入");
        }
        try {
            sender.send(userId, route.getTemplateCode(), params);
            NoticeDispatchRespDTO sent = new NoticeDispatchRespDTO();
            sent.setUserId(userId);
            sent.setChannel(channel);
            sent.setSent(true);
            return sent;
        } catch (RuntimeException ex) {
            String reason = ex.getMessage() == null || ex.getMessage().isBlank() ? "发送失败" : ex.getMessage();
            return unsent(userId, channel, reason);
        }
    }

    private static NoticeDispatchRespDTO unsent(Long userId, String channel, String reason) {
        NoticeDispatchRespDTO row = new NoticeDispatchRespDTO();
        row.setUserId(userId);
        row.setChannel(channel);
        row.setSent(false);
        row.setReason(reason);
        return row;
    }
}
