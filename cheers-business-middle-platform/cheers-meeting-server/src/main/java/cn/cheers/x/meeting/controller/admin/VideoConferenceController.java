package cn.cheers.x.meeting.controller.admin;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.meeting.api.dto.VideoConferenceCreateReqDTO;
import cn.cheers.x.meeting.api.dto.VideoConferenceRespDTO;
import cn.cheers.x.meeting.conference.MeetingConferenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 业务中台的创建会议入口。
 *
 * 管什么：接收标题、业务编号和参会人，返回钉钉给出的接入号和入会链接。
 * 不管什么：不分析预案里谁该参会。
 */
@Tag(name = "管理后台 - 视频会议")
@RestController
@RequestMapping("/meeting/video-conferences")
@Validated
public class VideoConferenceController {

    @Resource
    private MeetingConferenceService meetingConferenceService;

    @PostMapping
    @Operation(summary = "创建视频会议", description = "向钉钉会议创建。同一业务编号再次调用返回原来那场")
    public CommonResult<VideoConferenceRespDTO> create(@Valid @RequestBody VideoConferenceCreateReqDTO reqDTO) {
        return success(meetingConferenceService.create(reqDTO));
    }
}
