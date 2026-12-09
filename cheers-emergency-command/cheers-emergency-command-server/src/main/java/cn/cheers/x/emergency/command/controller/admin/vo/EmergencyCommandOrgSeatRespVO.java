package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 指挥组里的一个席位。席位名和职务说明是启动时从预案抄下的，人由指挥人员在这起事件里选定。
 */
@Data
public class EmergencyCommandOrgSeatRespVO {

    @Schema(description = "席位在这一组里的位置，选人时交回")
    private Integer index;

    @Schema(description = "席位，例如总指挥、副总指挥、成员")
    private String role;

    @Schema(description = "这一格显示的职务，例如办公室主任")
    private String postName;

    @Schema(description = "职务编号。supervising 分管领导，manager 经理，deputy 副经理")
    private String dutyCode;

    @Schema(description = "这个职务所属的部门")
    private String departmentName;

    @Schema(description = "已经选定的人。还没选时为空列表")
    private List<EmergencyCommandOrgPersonRespVO> persons;

    @Schema(description = "不再用来把两个人做成可切换的角。人员配置的三列和具体职务都不填")
    private List<EmergencyCommandOrgPersonRespVO> standIns;
}
