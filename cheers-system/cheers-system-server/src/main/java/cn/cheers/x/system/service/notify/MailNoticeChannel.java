package cn.cheers.x.system.service.notify;

import cn.cheers.x.system.api.notify.NoticeChannels;
import cn.cheers.x.system.service.mail.MailSendService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 邮件。邮箱由邮件发送按用户编号读取。调用方不传地址。
 */
@Component
public class MailNoticeChannel implements NoticeChannelSender {

    @Resource
    private MailSendService mailSendService;

    @Override
    public String channel() {
        return NoticeChannels.MAIL;
    }

    @Override
    public void send(Long userId, String templateCode, Map<String, Object> templateParams) {
        mailSendService.sendSingleMailToAdmin(userId, null, null, null, templateCode, templateParams);
    }
}
