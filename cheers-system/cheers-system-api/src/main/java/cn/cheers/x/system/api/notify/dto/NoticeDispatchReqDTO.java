package cn.cheers.x.system.api.notify.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 一次通知。业务只给通知编码和收件人，不指定站内信、邮件或短信。
 */
@Schema(description = "按业务配置发送通知")
@Data
public class NoticeDispatchReqDTO {

    @Schema(description = "业务通知编码", requiredMode = Schema.RequiredMode.REQUIRED, example = "field_group_assigned")
    @NotEmpty(message = "请填写通知编码")
    private String noticeCode;

    @Schema(description = "收件人。空列表表示这次没有人要通知。")
    @Valid
    private List<NoticeRecipientDTO> recipients;
}
