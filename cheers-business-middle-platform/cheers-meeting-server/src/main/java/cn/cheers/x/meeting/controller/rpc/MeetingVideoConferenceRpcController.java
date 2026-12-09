package cn.cheers.x.meeting.controller.rpc;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.meeting.api.MeetingVideoConferenceApi;
import cn.cheers.x.meeting.api.dto.VideoConferenceCreateReqDTO;
import cn.cheers.x.meeting.api.dto.VideoConferenceRespDTO;
import cn.cheers.x.meeting.conference.MeetingConferenceService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 供其它服务调用的创建会议接口。与管理后台入口写的是同一场会议。
 */
@RestController
@Validated
public class MeetingVideoConferenceRpcController implements MeetingVideoConferenceApi {

    @Resource
    private MeetingConferenceService meetingConferenceService;

    @Override
    public CommonResult<VideoConferenceRespDTO> create(VideoConferenceCreateReqDTO reqDTO) {
        return success(meetingConferenceService.create(reqDTO));
    }
}
