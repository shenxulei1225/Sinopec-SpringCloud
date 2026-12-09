package cn.cheers.x.system.service.notify;

import cn.cheers.x.system.api.notify.NoticeChannels;
import cn.cheers.x.system.service.sms.SmsSendService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 短信。手机号由短信发送按用户编号读取。调用方不传号码。
 */
@Component
public class SmsNoticeChannel implements NoticeChannelSender {

    @Resource
    private SmsSendService smsSendService;

    @Override
    public String channel() {
        return NoticeChannels.SMS;
    }

    @Override
    public void send(Long userId, String templateCode, Map<String, Object> templateParams) {
        smsSendService.sendSingleSmsToAdmin(null, userId, templateCode, templateParams);
    }
}
