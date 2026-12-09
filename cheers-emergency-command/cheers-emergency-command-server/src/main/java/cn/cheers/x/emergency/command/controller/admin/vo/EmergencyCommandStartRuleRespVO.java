package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 预案上已经写下的一级定义。研判选等级时对照着看。指挥只读，不在这里改预案。
 */
@Data
public class EmergencyCommandStartRuleRespVO {
    @Schema(description = "级别，与预案步骤的 methodKey 相同")
    private String level;
    @Schema(description = "等级名称，例如 I级（特别重大）。没写时为空")
    private String name;
    @Schema(description = "分级标准，照原文逐条。没写时为空列表")
    private List<String> criteria;
    @Schema(description = "原文点名的启动机构")
    private String starterOrg;
    @Schema(description = "启动和报告的要求")
    private String condition;
}
