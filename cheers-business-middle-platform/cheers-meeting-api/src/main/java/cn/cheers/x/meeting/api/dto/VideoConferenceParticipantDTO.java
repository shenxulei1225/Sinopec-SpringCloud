package cn.cheers.x.meeting.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 一次视频会议里的一行参会人。
 * 人员编号空着表示这一行还没有选定的人，不会发送通知。
 */
@Data
public class VideoConferenceParticipantDTO {

    @Schema(description = "选中这个人自己的部门。还没选定人时为空")
    private String department;

    @Schema(description = "应急小组里的职务")
    private String post;

    @Schema(description = "联系方式。还没选定人或没有手机号时为空")
    private String contact;

    @Schema(description = "人员编号。空着表示还没选定")
    private Long personId;

    @Schema(description = "姓名")
    private String name;

    @Schema(description = "操作人员点过拨打。不表示站内信已发或已读")
    private Boolean notified;

    @Schema(description = "这场会议的站内信已经发给这个人")
    private Boolean noticeSent;

    @Schema(description = "这个人已经读过这场会议的站内信")
    private Boolean noticeRead;
}
