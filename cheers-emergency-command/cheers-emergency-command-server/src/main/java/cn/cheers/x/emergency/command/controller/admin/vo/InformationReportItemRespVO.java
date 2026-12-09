package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/** 预案上的一行信息上报。收件方和表单名称没写时为空。 */
@Data
public class InformationReportItemRespVO {

    @Schema(description = "这一行的编号")
    private String code;

    @Schema(description = "表种：warning、initial、followup")
    private String sheet;

    @Schema(description = "预警通知、初报或续报")
    private String sheetLabel;

    @Schema(description = "什么时候发")
    private String whenText;

    @Schema(description = "发给谁。没写时为空。名单来自预案这一行")
    private List<String> recipients;

    @Schema(description = "这一行已经发出去的发送对象。还没发过时为空")
    private List<String> sentRecipients;

    @Schema(description = "续报可以多次填写。预警和初报不是")
    private Boolean repeatable;

    @Schema(description = "已经提交的各次。续报按提交顺序一条一条列")
    private List<InformationReportSubmissionRespVO> submissions;

    @Schema(description = "要用的表单名称。没指定时为空")
    private String formName;

    @Schema(description = "已经建好的表单编号。对不上时为空")
    private String formId;
}
