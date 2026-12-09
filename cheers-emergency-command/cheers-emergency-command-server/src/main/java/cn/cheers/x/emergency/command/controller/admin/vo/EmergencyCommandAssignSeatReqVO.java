package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 给这起事件指挥组里的一个席位选定人员。只换这一个席位，不改预案，也不改别的席位。
 */
@Data
public class EmergencyCommandAssignSeatReqVO {

    private static final int MAX_PERSONS = 50;

    @Schema(description = "事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "指挥组在事件名单里的位置，取指挥机构返回的 index")
    @NotNull(message = "没有指定指挥组")
    private Integer groupIndex;

    @Schema(description = "席位在这一组里的位置，取指挥机构返回的 index")
    @NotNull(message = "没有指定席位")
    private Integer seatIndex;

    @Schema(description = "用户目录的人员编号。空列表表示清空这个席位")
    @NotNull(message = "人员列表不能为空")
    @Size(max = MAX_PERSONS, message = "一个席位最多选 50 人")
    private List<Long> personIds;
}
