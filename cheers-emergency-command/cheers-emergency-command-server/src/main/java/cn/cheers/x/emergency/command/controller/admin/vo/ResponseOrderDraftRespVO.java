package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 打开指令单时已经填好的内容。人核对后可以改，再发出。
 */
@Data
public class ResponseOrderDraftRespVO {

    @Schema(description = "启动令或解除令")
    private String title;

    @Schema(description = "签发人。这起事件上没有组长时为空")
    private String issuer;

    @Schema(description = "签发时间")
    private String issuedAt;

    @Schema(description = "发令人。正在指挥的这个人在指挥机构里时才填上")
    private String transmitter;

    @Schema(description = "传令时间")
    private String transmittedAt;

    @Schema(description = "受理单位。这起事件设成公司的那一家。定不出为空")
    private String receiveOrg;

    @Schema(description = "受令单位。这起事件设成所属单位的那一家。定不出为空")
    private String receiveUnit;

    @Schema(description = "命令内容")
    private String content;

    @Schema(description = "填表人。正在指挥的这个人在指挥机构里时才填上")
    private String filler;

    @Schema(description = "指挥机构里已经写下的人")
    private List<ResponseOrderOptionRespVO> people;

    @Schema(description = "指挥机构里的组")
    private List<ResponseOrderOptionRespVO> groups;

    @Schema(description = "组织架构树。受理单位和受令单位都从这里选")
    private List<ResponseOrderOptionRespVO> units;

    @Schema(description = "预案表纸的版式")
    private String formConf;

    @Schema(description = "预案表纸的栏目")
    private List<String> formFields;
}
