package cn.cheers.x.system.controller.admin.notify.vo.route;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 可选通知模板")
@Data
public class NoticeTemplateOptionRespVO {

    @Schema(description = "模板编码")
    private String code;

    @Schema(description = "模板名称")
    private String name;
}
