package cn.cheers.x.meeting.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 创建一场视频会议。同一业务类型和业务编号只创建一次。
 */
@Data
public class VideoConferenceCreateReqDTO {

    @Schema(description = "会议标题")
    @NotBlank(message = "会议标题不能为空")
    private String title;

    @Schema(description = "哪类业务在开会，例如应急事件")
    @NotBlank(message = "业务类型不能为空")
    private String bizType;

    @Schema(description = "这场业务的编号。同一编号再次创建时返回原来那场")
    @NotBlank(message = "业务编号不能为空")
    private String bizId;

    @Schema(description = "参会人。人员编号空着的行不发送")
    private List<VideoConferenceParticipantDTO> participants = new ArrayList<>();
}
