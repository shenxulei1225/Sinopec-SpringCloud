package cn.cheers.x.module.dynamicbusiness.controller.admin.work;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 抢修方案选用标准作业的请求。
 *
 * 抢维为真时，holdersByKind 要带上每种许可点名的人。
 */
@Data
public class RepairSchemeComposeReqVO {

    @NotNull
    @Schema(description = "抢修方案编号")
    private Long schemeId;

    @NotEmpty
    @Schema(description = "选中的标准作业编号")
    private List<Long> standardWorkIds;

    @Schema(description = "抢维时为真：同时准备许可草稿")
    private boolean rush;

    @Schema(description = "每种许可证点名的人。键是许可证类型编号")
    private Map<String, List<Map<String, Object>>> holdersByKind;
}
