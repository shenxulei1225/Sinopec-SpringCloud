package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 指派这一起事件的现场工作组。
 * 已有职务可以换人、可以空着。可多条的职务可以再加一条，多出来的一条可以删掉。
 */
@Data
public class EmergencyCommandAssignFieldReqVO {

    @Schema(description = "事件编号")
    @NotBlank(message = "事件编号不能为空")
    private String eventId;

    @Schema(description = "这一起事件现场工作组的职务和人。人可以空着")
    @NotEmpty(message = "还没有职务")
    @Valid
    private List<Member> members;

    /** 一个职务，以及这一起事件上担任它的人。seatIndex 为空表示新加的一条。 */
    @Data
    public static class Member {

        @Schema(description = "职务在现场工作组里的位置。新加的一条不填")
        private Integer seatIndex;

        @Schema(description = "组内职务，例如组长、有关人员、专家")
        @NotBlank(message = "职务不能为空")
        private String role;

        @Schema(description = "用户目录的人员编号。空着表示这个职务还没有人")
        private Long personId;

        @Schema(description = "这个人自己的职务。换人后写这个，不再沿用预案上原来的职务。空着表示这个人没有职务")
        private String postName;
    }
}
