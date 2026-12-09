package cn.cheers.x.system.api.notify;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.system.api.notify.dto.NoticeDispatchReqDTO;
import cn.cheers.x.system.api.notify.dto.NoticeDispatchRespDTO;
import cn.cheers.x.system.service.notify.NoticeDispatchService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 业务通知入口。只转给通知服务，不在这里选择方式。
 */
@RestController
@Validated
public class NoticeDispatchApiImpl implements NoticeDispatchApi {

    @Resource
    private NoticeDispatchService noticeDispatchService;

    @Override
    public CommonResult<List<NoticeDispatchRespDTO>> dispatch(NoticeDispatchReqDTO reqDTO) {
        return success(noticeDispatchService.dispatch(reqDTO));
    }
}
