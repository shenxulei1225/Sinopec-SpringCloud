package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 把这一起事件里某个职务的当值人改成 A 角或 B 角。只换这一格，不改预案。
 */
@Data
public class EmergencyCommandStandInReqVO {

    @Schema(description = "事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "指挥图上这一格的编号")
    @NotBlank(message = "没有指定部门")
    private String groupId;

    @Schema(description = "席位在这一格里的位置，和指挥图上的顺序一致")
    @NotNull(message = "没有指定席位")
    private Integer seatIndex;

    @Schema(description = "席位名，例如组长")
    private String role;

    @Schema(description = "职务名称")
    @NotBlank(message = "没有指定职务")
    private String postName;

    @Schema(description = "职务编号。这一格写了编号时按编号核对 A、B 角")
    private String dutyCode;

    @Schema(description = "要改成的当值人，必须是这个职务的 A 角或 B 角")
    @NotNull(message = "没有指定人员")
    private Long personId;
}
