package cn.cheers.x.system.api.notify.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 查一场会议的站内信发到了谁、谁已经读过。
 * 只认模板参数里的接入号，不把别的会议算进来。
 */
@Schema(description = "RPC 服务 - 查询站内信是否已发、是否已读")
@Data
public class NotifyDeliveryReqDTO {

    @Schema(description = "站内信模板编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "站内信模板编码不能为空")
    private String templateCode;

    @Schema(description = "要查的人员编号", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "人员编号不能为空")
    private List<Long> userIds;

    @Schema(description = "这场会议的接入号。用来对上已经发出的那一条")
    private String accessNumber;
}
