package cn.cheers.x.emergency.command.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 新增一个节点。职务在保存节点之后再加。节点不再分小组或部门。 */
@Data
public class EmergencyCommandNodeSaveReqVO {

    /** 历史字段。页面不再填写。空着时记为「节点」。 */
    @Size(max = 8)
    private String kind;

    @NotBlank
    @Size(max = 64)
    private String name;

    /** 加到哪一份预案下面。不传时只建节点，不挂预案。 */
    private Long planId;
}
