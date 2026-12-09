package cn.cheers.x.system.api.notify.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 一位收件人。编号是组织架构里的用户编号。模板参数按这一位填写，例如担任的职务。
 */
@Schema(description = "通知收件人")
@Data
public class NoticeRecipientDTO {

    @Schema(description = "用户编号")
    private Long userId;

    @Schema(description = "填进这一位通知里的内容")
    private Map<String, Object> templateParams;
}
