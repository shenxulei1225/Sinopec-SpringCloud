package cn.cheers.x.module.dynamicbusiness.api.datapermission.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 挂在一个部门上的一条职务。只给选择职务用，不含人。
 */
@Data
@Schema(description = "部门上的一条职务")
public class DutyPostBriefDTO {

    @Schema(description = "职务编号")
    private Long dutyPostId;

    @Schema(description = "职务名称")
    private String name;

    @Schema(description = "所属部门编号")
    private Long departmentId;
}
