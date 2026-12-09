package cn.cheers.x.emergency.command.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 给一个已有节点加一条职务。 */
@Data
public class EmergencyCommandNodeDutySaveReqVO {

    @NotNull
    private Long nodeId;

    @NotBlank
    @Size(max = 64)
    private String name;

    /** true：预案上可以加多条。false：这个节点里只能有一条 */
    @NotNull
    private Boolean repeatable;
}
