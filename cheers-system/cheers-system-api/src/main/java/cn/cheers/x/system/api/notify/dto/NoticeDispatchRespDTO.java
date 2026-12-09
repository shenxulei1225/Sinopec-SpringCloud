package cn.cheers.x.system.api.notify.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 一位收件人、一种通知方式的结果。sent 为 false 时 reason 说明为什么没发出。
 */
@Schema(description = "通知发送结果")
@Data
public class NoticeDispatchRespDTO {

    @Schema(description = "用户编号")
    private Long userId;

    @Schema(description = "通知方式：inbox 站内信，mail 邮件，sms 短信")
    private String channel;

    @Schema(description = "这一方式是否已经发出")
    private boolean sent;

    @Schema(description = "没发出时的原因")
    private String reason;
}
