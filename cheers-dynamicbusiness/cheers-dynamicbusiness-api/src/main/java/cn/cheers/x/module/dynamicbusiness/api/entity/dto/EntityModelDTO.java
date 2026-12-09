package cn.cheers.x.module.dynamicbusiness.api.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 一本目录下的一个型号：编号、编码、名称。
 */
@Schema(description = "RPC 服务 - 型号简要信息")
@Data
public class EntityModelDTO {

    @Schema(description = "型号 id")
    private Long id;

    @Schema(description = "型号编码")
    private String code;

    @Schema(description = "型号名称")
    private String name;
}
