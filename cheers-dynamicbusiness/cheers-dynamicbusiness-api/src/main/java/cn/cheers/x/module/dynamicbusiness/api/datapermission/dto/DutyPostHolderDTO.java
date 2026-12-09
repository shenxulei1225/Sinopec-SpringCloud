package cn.cheers.x.module.dynamicbusiness.api.datapermission.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 职务管理里，一个职务上的一个人。
 * 只表示这个人被分到这个职务，不是任职。
 */
@Data
@Schema(description = "职务上的一个人")
public class DutyPostHolderDTO {

    @Schema(description = "职务名称")
    private String dutyName;

    @Schema(description = "职务编号。席位写了编号时按编号找人")
    private String dutyCode;

    @Schema(description = "职务目录里的这条职务。按职务编号查人时才有")
    private Long dutyPostId;

    @Schema(description = "用户目录里的人员编号")
    private Long userId;

    @Schema(description = "人员姓名。按职务编号查人时带上")
    private String userName;
}
