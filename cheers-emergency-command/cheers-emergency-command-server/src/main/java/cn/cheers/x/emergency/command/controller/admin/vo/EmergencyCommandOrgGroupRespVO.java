package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 这一起事件上已经写下的一组指挥班子。
 */
@Data
public class EmergencyCommandOrgGroupRespVO {

    @Schema(description = "这一组在事件名单里的位置，调整负责人时交回")
    private Integer index;

    @Schema(description = "框的编号。和父框对上")
    private String id;

    @Schema(description = "部门或指挥组名称")
    private String name;

    @Schema(description = "框里的第二行。没有第二行时为空")
    private String secondName;

    @Schema(description = "父框编号。顶层为空")
    private String parentId;

    @Schema(description = "down 表示下级，right 表示右侧挂靠，row-left / row-right 表示和父框同一行。顶层为空")
    private String attach;

    @Schema(description = "lead 表示实线管理流程，support 表示虚线支持流程。空着按实线")
    private String line;

    @Schema(description = "除了父框，还要用虚线连到的框")
    private List<String> supportTo;

    @Schema(description = "这一组的职责")
    private String duties;

    @Schema(description = "这一框用哪一级的人。集团、公司、所属单位。空着表示沿用父框")
    private String orgTier;

    @Schema(description = "不是常设机构时才有。框上短标注、成立条件、组长从哪来")
    private EmergencyCommandOrgFormationRespVO formation;

    @Schema(description = "这一格的负责人。还没对上人时为空")
    private EmergencyCommandOrgPersonRespVO head;

    @Schema(description = "预案要求的席位。人在负责人上，不在席位上再填一遍")
    private List<EmergencyCommandOrgSeatRespVO> seats;
}
