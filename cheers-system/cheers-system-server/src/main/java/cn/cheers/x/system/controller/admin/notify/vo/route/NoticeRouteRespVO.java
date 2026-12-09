package cn.cheers.x.system.controller.admin.notify.vo.route;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 业务通知方式")
@Data
public class NoticeRouteRespVO {

    @Schema(description = "编号")
    private Long id;

    @Schema(description = "业务通知编码")
    private String noticeCode;

    @Schema(description = "通知方式：inbox 站内信，mail 邮件，sms 短信")
    private String channel;

    @Schema(description = "模板编码")
    private String templateCode;

    @Schema(description = "0 开启，1 停用")
    private Integer status;

    @Schema(description = "备注")
    private String remark;
}
