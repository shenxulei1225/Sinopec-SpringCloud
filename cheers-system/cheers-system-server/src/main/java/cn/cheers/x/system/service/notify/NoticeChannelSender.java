package cn.cheers.x.system.service.notify;

import java.util.Map;

/**
 * 一种通知方式的发送。地址从用户编号读取，调用方不传邮箱或手机号。
 * 发不出去时抛出运行时异常，由调度记下原因，不改用另一种方式。
 */
public interface NoticeChannelSender {

    /** 配置里的方式名：inbox、mail 或 sms。 */
    String channel();

    /**
     * 给这一位发这一份模板。
     *
     * @param userId 组织架构里的用户编号
     * @param templateCode 这一方式自己的模板
     * @param templateParams 填进模板的内容
     */
    void send(Long userId, String templateCode, Map<String, Object> templateParams);
}
