package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 签署码，以及手机已经交回的签名。还没签时图是空的。
 */
@Data
public class ResponseOrderSignTicketRespVO {

    @Schema(description = "这一次的签署码")
    private String token;

    @Schema(description = "审核人")
    private String reviewer;

    @Schema(description = "手写签名。还没签时为空")
    private String image;

    @Schema(description = "审核时间。还没签时为空")
    private String reviewedAt;
}
