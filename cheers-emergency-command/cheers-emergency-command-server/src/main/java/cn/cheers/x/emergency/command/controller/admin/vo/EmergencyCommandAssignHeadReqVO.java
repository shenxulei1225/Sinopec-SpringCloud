package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 调整这起事件里一个部门的负责人。只换这一格，不改预案，也不改这个场站平时的任职。
 * 人员编号空着表示清空这一格。
 */
@Data
public class EmergencyCommandAssignHeadReqVO {

    @Schema(description = "事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "部门在事件名单里的位置，取指挥机构返回的 index")
    @NotNull(message = "没有指定部门")
    private Integer groupIndex;

    @Schema(description = "用户目录的人员编号。空着表示清空这一格")
    private Long personId;
}
