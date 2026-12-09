package cn.cheers.x.system.api.notify.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 一个已经收到这场会议站内信的人。
 * 已读为 true。发出了还没读为 false。没有这条信的人不返回。
 */
@Schema(description = "RPC 服务 - 站内信发送与已读")
@Data
public class NotifyDeliveryRespDTO {

    @Schema(description = "人员编号")
    private Long userId;

    @Schema(description = "true 已读，false 已发未读")
    private Boolean readStatus;
}
