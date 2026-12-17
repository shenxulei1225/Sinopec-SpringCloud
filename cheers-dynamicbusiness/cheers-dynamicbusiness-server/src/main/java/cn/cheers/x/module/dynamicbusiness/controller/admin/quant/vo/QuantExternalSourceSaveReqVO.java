package cn.cheers.x.module.dynamicbusiness.controller.admin.quant.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 保存一个外部数据源。令牌留空表示不改原来的值。
 */
@Data
public class QuantExternalSourceSaveReqVO {

    @Schema(description = "数据源名称")
    @NotBlank(message = "请填写数据源名称")
    private String name;

    @Schema(description = "是否启用")
    @NotNull(message = "请选择是否启用")
    private Boolean enabled;

    @Schema(description = "这次填写的令牌")
    private List<SecretSlot> secrets;

    @Data
    public static class SecretSlot {

        @Schema(description = "令牌名称，例如访问键、访问密钥")
        private String name;

        @Schema(description = "令牌内容。留空则保留已保存的值")
        private String value;
    }
}
