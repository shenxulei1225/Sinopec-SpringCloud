package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "保存一个部门在一份预案里的 A 岗和 B 岗。两个职务都空时删掉这一行")
@Data
public class EmergencyCommandRosterSaveReqVO {

    @Schema(description = "管理单元目录。organization 或 facility")
    @NotBlank(message = "请选择管理单元")
    private String registry;

    @Schema(description = "管理单元编号")
    @NotNull(message = "请选择管理单元")
    private Long unitId;

    @Schema(description = "预案编号")
    @NotNull(message = "请选择预案")
    private Long planId;

    @Schema(description = "部门编号")
    @NotNull(message = "请选择部门")
    private Long departmentId;

    @Schema(description = "部门名称。必须是这个部门现在的名称")
    @NotBlank(message = "请选择部门")
    private String departmentName;

    @Schema(description = "A 岗职务。空表示不选")
    private Long postAId;

    @Schema(description = "B 岗职务。空表示不选")
    private Long postBId;
}
