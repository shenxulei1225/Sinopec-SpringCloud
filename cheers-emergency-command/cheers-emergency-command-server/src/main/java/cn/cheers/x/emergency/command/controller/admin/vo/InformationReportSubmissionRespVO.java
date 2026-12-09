package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/** 已经提交的一次报告。续报可以有多次，每一次单独一条。 */
@Data
public class InformationReportSubmissionRespVO {

    @Schema(description = "脉络上这一次的编号")
    private String recordId;

    @Schema(description = "提交时间")
    private String at;

    @Schema(description = "这一次实际发给的对象")
    private List<String> recipients;
}
