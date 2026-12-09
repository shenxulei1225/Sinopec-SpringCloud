package cn.cheers.x.module.dynamicbusiness.api.datapermission.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 某个管理单元上、今天仍在任的一条任职：职务名称和人员编号。
 */
@Data
@Schema(description = "今天在任的职务和人")
public class ActiveHolderDTO {

    @Schema(description = "职务名称。和预案上的部门名逐字对照")
    private String postName;

    @Schema(description = "人员编号。和用户目录、登录账号是同一个编号")
    private Long userId;
}
