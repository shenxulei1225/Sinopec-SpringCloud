package cn.cheers.x.system.service.notify;

import cn.cheers.x.system.api.notify.dto.NoticeDispatchReqDTO;
import cn.cheers.x.system.api.notify.dto.NoticeDispatchRespDTO;
import cn.cheers.x.system.dal.dataobject.notify.NoticeRouteDO;
import cn.cheers.x.system.dal.mysql.notify.NoticeRouteMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 读取这一业务已开启的通知方式，再交给各方式发送。
 * 不管业务什么时候调用。不在这里补配置，也不因为缺配置改走站内信。
 */
@Service
public class NoticeDispatchServiceImpl implements NoticeDispatchService {

    @Resource
    private NoticeRouteMapper noticeRouteMapper;
    @Resource
    private List<NoticeChannelSender> channelSenders;

    @Override
    public List<NoticeDispatchRespDTO> dispatch(NoticeDispatchReqDTO req) {
        List<NoticeRouteDO> routes = noticeRouteMapper.selectEnabled(req.getNoticeCode());
        return NoticeDispatcher.dispatch(routes, req.getRecipients(), sendersByChannel());
    }

    private Map<String, NoticeChannelSender> sendersByChannel() {
        Map<String, NoticeChannelSender> senders = new LinkedHashMap<>();
        if (channelSenders == null) {
            return senders;
        }
        for (NoticeChannelSender sender : channelSenders) {
            if (sender != null && sender.channel() != null) {
                senders.put(sender.channel(), sender);
            }
        }
        return senders;
    }
}
