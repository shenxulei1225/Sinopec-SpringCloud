package cn.cheers.x.module.dynamicbusiness.controller.admin.quant.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 数据源列表的一行。只有令牌名称，没有令牌原文。
 */
@Data
public class QuantExternalSourceRespVO {

    @Schema(description = "编号")
    private Long id;

    @Schema(description = "数据源名称")
    private String name;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "已经配置的令牌名称")
    private List<String> configuredSecrets;
}
