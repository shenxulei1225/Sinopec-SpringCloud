package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 手机扫开签署码后交回的手写签名。
 */
@Data
public class ResponseOrderSignReqVO {

    @Schema(description = "这一次的签署码")
    @NotBlank(message = "这张签署码已经失效")
    private String token;

    @Schema(description = "手写签名")
    @NotBlank(message = "签名没有写下")
    private String image;
}
