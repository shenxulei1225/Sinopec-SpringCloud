package cn.cheers.x.module.dynamicbusiness.controller.admin.work;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 按已发布的抢修流程生成这一次方案草稿。
 *
 * 介质取油或气。进罐为真时不再看介质和吊装。
 * 抢维为真时，holdersByKind 要带上每种许可点名的人。
 */
@Data
public class RepairSchemeGenerateReqVO {

    @NotNull
    @Schema(description = "已经处于响应中的应急事件编号")
    private Long eventId;

    @Schema(description = "事故介质。油或气。进罐时可以不填")
    private String medium;

    @Schema(description = "这一次要换管吊装")
    private boolean lift;

    @Schema(description = "这一次是进罐检查")
    private boolean confined;

    @Schema(description = "抢维时为真：选用后按许可证类型准备草稿")
    private boolean rush;

    @Schema(description = "每种许可证点名的人。键是许可证类型编号")
    private Map<String, List<Map<String, Object>>> holdersByKind;
}
