package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Map;

/** 打开这一次上报时已经填好的内容。人核对后可以改，再提交。 */
@Data
public class InformationReportDraftRespVO {

    @Schema(description = "这一行的编号")
    private String code;

    @Schema(description = "表种")
    private String sheet;

    @Schema(description = "预警通知、初报或续报")
    private String sheetLabel;

    @Schema(description = "什么时候发")
    private String whenText;

    @Schema(description = "这一张单交给谁")
    private List<String> recipients;

    @Schema(description = "表单名称")
    private String formName;

    @Schema(description = "表单编号")
    private String formId;

    @Schema(description = "表的版式")
    private String formConf;

    @Schema(description = "表的栏目")
    private List<String> formFields;

    @Schema(description = "已经能填上的格子。键是栏目编号")
    private Map<String, Object> values;
}
