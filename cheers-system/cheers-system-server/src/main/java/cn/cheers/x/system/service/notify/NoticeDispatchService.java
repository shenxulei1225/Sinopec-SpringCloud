package cn.cheers.x.system.service.notify;

import cn.cheers.x.system.api.notify.dto.NoticeDispatchReqDTO;
import cn.cheers.x.system.api.notify.dto.NoticeDispatchRespDTO;

import java.util.List;

/**
 * 按业务通知编码发送。方式只来自配置。
 */
public interface NoticeDispatchService {

    /**
     * 给这些收件人按配置发送。
     * 没有配置时每人一条未发出，不另选方式。一种方式失败不抛出，写在结果里。
     */
    List<NoticeDispatchRespDTO> dispatch(NoticeDispatchReqDTO req);
}
