package cn.cheers.x.meeting.conference;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DingTalkVideoConferenceClientTest {

    @Test
    void readsAccessNumberAndLink() {
        DingTalkVideoConferenceClient.CreatedConference meeting = DingTalkVideoConferenceClient.readConference(
                "{\"conferenceId\":\"681234\",\"externalLinkUrl\":\"https://meeting.dingtalk.com/j/abc\",\"conferencePassword\":\"2468\"}");
        assertEquals("681234", meeting.accessNumber());
        assertEquals("https://meeting.dingtalk.com/j/abc", meeting.joinLink());
        assertEquals("2468", meeting.password());
    }

    @Test
    void rejectsWhenDingTalkOmitsTheLink() {
        ServiceException error = assertThrows(ServiceException.class, () ->
                DingTalkVideoConferenceClient.readConference("{\"conferenceId\":\"681234\"}"));
        assertEquals("钉钉没有返回接入号或入会链接", error.getMessage());
    }
}
