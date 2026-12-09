package cn.cheers.x.system.service.notify;

import cn.cheers.x.system.api.notify.NoticeChannels;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 站内信。收件人就是用户编号，不另查邮箱或手机号。
 */
@Component
public class InboxNoticeChannel implements NoticeChannelSender {

    @Resource
    private NotifySendService notifySendService;

    @Override
    public String channel() {
        return NoticeChannels.INBOX;
    }

    @Override
    public void send(Long userId, String templateCode, Map<String, Object> templateParams) {
        Long messageId = notifySendService.sendSingleNotifyToAdmin(userId, templateCode, templateParams);
        if (messageId == null) {
            throw new IllegalStateException("站内信模板已停用");
        }
    }
}
