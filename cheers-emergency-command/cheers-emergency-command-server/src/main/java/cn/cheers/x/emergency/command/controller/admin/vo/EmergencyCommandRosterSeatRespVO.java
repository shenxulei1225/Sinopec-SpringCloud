package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Schema(description = "一个部门在一份预案里的 A 岗和 B 岗。岗上选的是职务，人从任职读取")
@Data
public class EmergencyCommandRosterSeatRespVO {

    @Schema(description = "已保存的配置行编号。还没选过职务时为空")
    private Long id;

    @Schema(description = "预案编号")
    private Long planId;

    @Schema(description = "预案名称")
    private String planName;

    @Schema(description = "部门编号")
    private Long departmentId;

    @Schema(description = "部门")
    private String departmentName;

    @Schema(description = "这个部门已经建好的职务。没有职务时为空")
    private List<DutyChoice> duties = new ArrayList<>();

    @Schema(description = "A 岗所选职务。还没选时为空")
    private Long postAId;

    @Schema(description = "A 岗职务名称")
    private String postAName;

    @Schema(description = "A 岗任职人。多位用顿号接上。没选职务或没有任职人时为空")
    private String postAHolders;

    @Schema(description = "B 岗所选职务。还没选时为空")
    private Long postBId;

    @Schema(description = "B 岗职务名称")
    private String postBName;

    @Schema(description = "B 岗任职人。多位用顿号接上。没选职务或没有任职人时为空")
    private String postBHolders;

    @Data
    @Schema(description = "部门上的一条职务")
    public static class DutyChoice {

        @Schema(description = "职务编号")
        private Long id;

        @Schema(description = "职务名称")
        private String name;
    }
}
