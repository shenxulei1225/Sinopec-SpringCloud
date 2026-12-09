package cn.cheers.x.meeting.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 已经创建的一场视频会议。接入号和入会链接来自视频会议系统。
 */
@Data
public class VideoConferenceRespDTO {

    @Schema(description = "会议标题")
    private String title;

    @Schema(description = "接入号")
    private String accessNumber;

    @Schema(description = "入会链接")
    private String joinLink;

    @Schema(description = "会议密码。视频会议系统没返回时为空")
    private String password;

    @Schema(description = "建会时间")
    private LocalDateTime createdAt;

    @Schema(description = "参会人，含是否已通知")
    private List<VideoConferenceParticipantDTO> participants = new ArrayList<>();
}
