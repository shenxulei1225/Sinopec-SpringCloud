package cn.cheers.x.meeting.api;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.meeting.api.dto.VideoConferenceCreateReqDTO;
import cn.cheers.x.meeting.api.dto.VideoConferenceRespDTO;
import cn.cheers.x.meeting.enums.ApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 创建视频会议。调用方只拿到接入号和入会链接，不接触钉钉凭证。
 */
@FeignClient(name = ApiConstants.NAME)
@Tag(name = "RPC 服务 - 视频会议")
public interface MeetingVideoConferenceApi {

    String PREFIX = ApiConstants.PREFIX + "/video-conference";

    @PostMapping(PREFIX + "/create")
    @Operation(summary = "创建视频会议。同一业务编号再次调用返回原来那场")
    CommonResult<VideoConferenceRespDTO> create(@Valid @RequestBody VideoConferenceCreateReqDTO reqDTO);
}
