package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 给一个组织节点设机构层级。级别空着表示清除。 */
@Data
@Schema(description = "保存机构层级")
public class EmergencyOrgLevelSaveReqVO {

    @NotNull(message = "请选择组织节点")
    @Schema(description = "组织节点编号")
    private Long organizationId;

    @Schema(description = "集团、公司或所属单位。空着表示清除")
    private String level;
}
