package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 用户目录里的一个人。事件上只存编号，姓名在显示或搜索时查出来。
 */
@Data
public class EmergencyCommandOrgPersonRespVO {

    @Schema(description = "用户目录的人员编号")
    private String id;

    @Schema(description = "姓名。编号在用户目录里查不到时为「人员不存在」")
    private String name;

    @Schema(description = "手机。用户目录和登录账号都没有时为空")
    private String mobile;

    @Schema(description = "邮箱。登录账号没有时为空")
    private String email;

    @Schema(description = "A 角或 B 角。普通名单不填")
    private String mark;
}
