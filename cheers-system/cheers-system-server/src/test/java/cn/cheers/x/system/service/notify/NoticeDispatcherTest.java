package cn.cheers.x.system.service.notify;

import cn.cheers.x.system.api.notify.NoticeChannels;
import cn.cheers.x.system.api.notify.dto.NoticeDispatchRespDTO;
import cn.cheers.x.system.api.notify.dto.NoticeRecipientDTO;
import cn.cheers.x.system.dal.dataobject.notify.NoticeRouteDO;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoticeDispatcherTest {

    @Test
    void missingConfigDoesNotSendInbox() {
        NoticeRecipientDTO person = recipient(7L);
        List<NoticeDispatchRespDTO> results = NoticeDispatcher.dispatch(List.of(), List.of(person), Map.of());
        assertEquals(1, results.size());
        assertFalse(results.get(0).isSent());
        assertEquals(NoticeDispatcher.NOT_CONFIGURED, results.get(0).getReason());
        assertEquals(7L, results.get(0).getUserId());
    }

    @Test
    void eachBusinessUsesItsOwnChannels() {
        List<String> sent = new ArrayList<>();
        Map<String, NoticeChannelSender> senders = Map.of(
                NoticeChannels.INBOX, recorder(NoticeChannels.INBOX, sent),
                NoticeChannels.MAIL, recorder(NoticeChannels.MAIL, sent));
        List<NoticeDispatchRespDTO> inboxOnly = NoticeDispatcher.dispatch(
                List.of(route(NoticeChannels.INBOX, "field_group_assigned")),
                List.of(recipient(7L)),
                senders);
        assertEquals(List.of("inbox:7"), sent);
        assertTrue(inboxOnly.get(0).isSent());

        sent.clear();
        List<NoticeDispatchRespDTO> both = NoticeDispatcher.dispatch(
                List.of(route(NoticeChannels.INBOX, "meeting"), route(NoticeChannels.MAIL, "meeting_mail")),
                List.of(recipient(8L)),
                senders);
        assertEquals(List.of("inbox:8", "mail:8"), sent);
        assertEquals(2, both.size());
        assertTrue(both.get(0).isSent());
        assertTrue(both.get(1).isSent());
    }

    @Test
    void oneChannelFailureDoesNotStopTheOther() {
        NoticeChannelSender failing = new NoticeChannelSender() {
            @Override
            public String channel() {
                return NoticeChannels.MAIL;
            }

            @Override
            public void send(Long userId, String templateCode, Map<String, Object> templateParams) {
                throw new IllegalStateException("没有邮箱");
            }
        };
        List<String> sent = new ArrayList<>();
        List<NoticeDispatchRespDTO> results = NoticeDispatcher.dispatch(
                List.of(route(NoticeChannels.MAIL, "mail"), route(NoticeChannels.INBOX, "inbox")),
                List.of(recipient(9L)),
                Map.of(NoticeChannels.MAIL, failing, NoticeChannels.INBOX, recorder(NoticeChannels.INBOX, sent)));
        assertEquals("没有邮箱", results.get(0).getReason());
        assertFalse(results.get(0).isSent());
        assertTrue(results.get(1).isSent());
        assertEquals(List.of("inbox:9"), sent);
    }

    private static NoticeRecipientDTO recipient(Long userId) {
        NoticeRecipientDTO row = new NoticeRecipientDTO();
        row.setUserId(userId);
        row.setTemplateParams(Map.of("eventName", "泄漏", "role", "组长"));
        return row;
    }

    private static NoticeRouteDO route(String channel, String templateCode) {
        NoticeRouteDO row = new NoticeRouteDO();
        row.setChannel(channel);
        row.setTemplateCode(templateCode);
        row.setStatus(0);
        return row;
    }

    private static NoticeChannelSender recorder(String channel, List<String> sent) {
        return new NoticeChannelSender() {
            @Override
            public String channel() {
                return channel;
            }

            @Override
            public void send(Long userId, String templateCode, Map<String, Object> templateParams) {
                sent.add(channel + ":" + userId);
            }
        };
    }
}
