package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;
import java.util.Map;

/** 按预案上的一行信息上报提交。不靠步骤上挂的表。 */
@Data
public class InformationReportSubmitReqVO {

    @Schema(description = "应急事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "预案信息上报安排里的这一行编号")
    @NotBlank(message = "请选择这一次上报")
    private String code;

    @Schema(description = "这次填进信息表的值。键是表单栏目标识")
    private Map<String, Object> formData;

    @Schema(description = "这一次勾选的发送对象。只能是预案这一行已经写下的名字")
    private List<String> recipients;
}
