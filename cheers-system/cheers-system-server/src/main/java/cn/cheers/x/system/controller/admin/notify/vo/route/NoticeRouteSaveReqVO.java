package cn.cheers.x.system.controller.admin.notify.vo.route;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 保存一条业务通知方式。编号为空是新增，有编号是修改这一条。
 */
@Schema(description = "管理后台 - 业务通知方式保存")
@Data
public class NoticeRouteSaveReqVO {

    @Schema(description = "编号。新增时不传")
    private Long id;

    @Schema(description = "业务通知编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "请填写业务通知编码")
    @Size(max = 64, message = "业务通知编码不超过 64 个字符")
    private String noticeCode;

    @Schema(description = "通知方式：inbox 站内信，mail 邮件，sms 短信", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "请选择通知方式")
    @Size(max = 16, message = "通知方式不正确")
    private String channel;

    @Schema(description = "这一方式使用的模板编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "请选择模板")
    @Size(max = 64, message = "模板编码不超过 64 个字符")
    private String templateCode;

    @Schema(description = "0 开启，1 停用", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择是否开启")
    private Integer status;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注不超过 255 个字")
    private String remark;
}
