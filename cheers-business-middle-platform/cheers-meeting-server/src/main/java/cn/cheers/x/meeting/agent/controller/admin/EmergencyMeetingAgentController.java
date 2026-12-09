package cn.cheers.x.meeting.agent.controller.admin;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.meeting.agent.EmergencyMeetingAgentService;
import cn.cheers.x.meeting.api.dto.VideoConferenceRespDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 应急会议智能体入口。
 *
 * 管什么：按事件上的预案部门启动一场应急会议，并返回会议信息和通知结果。
 * 不管什么：不在应急事件上另写一个会议号。
 */
@Tag(name = "管理后台 - 应急会议智能体")
@RestController
@RequestMapping("/emergency-meeting-agent")
@Validated
public class EmergencyMeetingAgentController {

    @Resource
    private EmergencyMeetingAgentService emergencyMeetingAgentService;

    @PostMapping("/start")
    @Operation(summary = "启动应急会议", description = "分析预案部门后调用创建会议。已经创建过则打开原来那场")
    public CommonResult<VideoConferenceRespDTO> start(@Valid @RequestBody StartReq req) {
        return success(emergencyMeetingAgentService.start(req.getEventId()));
    }

    @PostMapping("/dialed")
    @Operation(summary = "记下已拨打", description = "这一行点了拨打。不另建会议，不再发站内信，不改变通知已发或已读")
    public CommonResult<Boolean> dialed(@Valid @RequestBody DialedReq req) {
        emergencyMeetingAgentService.dialed(req.getEventId(), req.getPersonId());
        return success(true);
    }

    /** 启动这一起事件的应急会议。 */
    @Data
    public static class StartReq {

        @Schema(description = "应急事件编号")
        @NotBlank(message = "事件编号不能为空")
        private String eventId;
    }

    /** 这一行点了拨打。事件编号和人员编号都要有。 */
    @Data
    public static class DialedReq {

        @Schema(description = "应急事件编号")
        @NotBlank(message = "事件编号不能为空")
        private String eventId;

        @Schema(description = "这一行的人员编号")
        @NotNull(message = "人员编号不能为空")
        private Long personId;
    }
}
