package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 一个组织节点已经设好的机构层级。 */
@Data
@Schema(description = "机构层级")
public class EmergencyOrgLevelRespVO {

    @Schema(description = "组织节点编号")
    private Long organizationId;

    @Schema(description = "集团、公司或所属单位")
    private String level;
}
