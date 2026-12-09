package cn.cheers.x.system.api.notify;

/**
 * 通知方式。配置表的 channel 只用这三个值。
 * 站内信是 inbox，邮件是 mail，短信是 sms。
 */
public final class NoticeChannels {

    /** 站内信。收件人是组织架构里的用户编号。 */
    public static final String INBOX = "inbox";
    /** 邮件。地址由邮件发送按用户编号读取。 */
    public static final String MAIL = "mail";
    /** 短信。手机号由短信发送按用户编号读取。 */
    public static final String SMS = "sms";

    private NoticeChannels() {
    }
}
