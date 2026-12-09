package cn.cheers.x.module.dynamicbusiness.api.datapermission.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 一本目录声明的一条直接归属：记录上的哪个字段指向哪本目录，保存时是否必填。
 */
@Schema(description = "RPC 服务 - 目录归属声明")
@Data
public class OwnershipDeclarationDTO {

    @Schema(description = "记录上的归属字段编码", example = "facility_id")
    private String fieldCode;

    @Schema(description = "归属字段名称", example = "所属场站")
    private String fieldName;

    @Schema(description = "指向的目录注册编码", example = "facility")
    private String targetRegistryCode;

    @Schema(description = "保存时是否必填")
    private Boolean required;
}
