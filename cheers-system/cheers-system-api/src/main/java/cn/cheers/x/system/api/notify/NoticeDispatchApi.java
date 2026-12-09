package cn.cheers.x.system.api.notify;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.system.api.notify.dto.NoticeDispatchReqDTO;
import cn.cheers.x.system.api.notify.dto.NoticeDispatchRespDTO;
import cn.cheers.x.system.enums.ApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 业务通知入口。调用方只提交收件人和通知编码。
 * 走站内信、邮件还是短信，读这个编码上已经配置的方式。没有配置就不发，也不另选一种方式。
 */
@FeignClient(name = ApiConstants.NAME)
@Tag(name = "RPC 服务 - 业务通知")
public interface NoticeDispatchApi {

    String PREFIX = ApiConstants.PREFIX + "/notice/dispatch";

    @PostMapping(PREFIX)
    @Operation(summary = "按业务配置发送通知")
    CommonResult<List<NoticeDispatchRespDTO>> dispatch(@Valid @RequestBody NoticeDispatchReqDTO reqDTO);
}
