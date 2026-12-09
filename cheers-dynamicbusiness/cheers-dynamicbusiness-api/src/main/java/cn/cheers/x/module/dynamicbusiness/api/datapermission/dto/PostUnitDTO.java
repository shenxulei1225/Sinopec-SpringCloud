package cn.cheers.x.module.dynamicbusiness.api.datapermission.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 登录人今天的一条任职：挂在哪本目录的哪一个单元。
 */
@Data
@Schema(description = "任职所在单元")
public class PostUnitDTO {

    @Schema(description = "管理单元目录。组织、场站等")
    private String registryCode;

    @Schema(description = "管理单元编号")
    private Long unitId;
}
