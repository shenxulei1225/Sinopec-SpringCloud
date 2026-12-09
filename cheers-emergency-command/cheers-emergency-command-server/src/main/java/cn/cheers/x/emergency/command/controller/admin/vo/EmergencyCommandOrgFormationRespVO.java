package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 这个框不是常设机构时才有。
 * 架构图读 mark。详情读 activate、leader。
 * standing 固定为 false。后期按它和 activate 判断这次响应要不要成立这一组。
 */
@Data
public class EmergencyCommandOrgFormationRespVO {

    @Schema(description = "固定为 false。有这一份就表示不是常设机构")
    private Boolean standing;

    @Schema(description = "架构图这个框上的短标注")
    private String mark;

    @Schema(description = "什么时候、由谁下令成立")
    private String activate;

    @Schema(description = "组长从哪来")
    private String leader;
}
