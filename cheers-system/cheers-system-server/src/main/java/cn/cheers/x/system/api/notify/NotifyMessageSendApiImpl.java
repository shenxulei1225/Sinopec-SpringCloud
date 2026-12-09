package cn.cheers.x.system.api.notify;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.system.api.notify.dto.NotifyDeliveryReqDTO;
import cn.cheers.x.system.api.notify.dto.NotifyDeliveryRespDTO;
import cn.cheers.x.system.api.notify.dto.NotifySendSingleToUserReqDTO;
import cn.cheers.x.system.dal.dataobject.notify.NotifyMessageDO;
import cn.cheers.x.system.service.notify.NotifyMessageService;
import cn.cheers.x.system.service.notify.NotifySendService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

@RestController // 提供 RESTful API 接口，给 Feign 调用
@Validated
public class NotifyMessageSendApiImpl implements NotifyMessageSendApi {

    @Resource
    private NotifySendService notifySendService;
    @Resource
    private NotifyMessageService notifyMessageService;

    @Override
    public CommonResult<Long> sendSingleMessageToAdmin(NotifySendSingleToUserReqDTO reqDTO) {
        return success(notifySendService.sendSingleNotifyToAdmin(reqDTO.getUserId(),
                reqDTO.getTemplateCode(), reqDTO.getTemplateParams()));
    }

    @Override
    public CommonResult<Long> sendSingleMessageToMember(NotifySendSingleToUserReqDTO reqDTO) {
        return success(notifySendService.sendSingleNotifyToMember(reqDTO.getUserId(),
                reqDTO.getTemplateCode(), reqDTO.getTemplateParams()));
    }

    @Override
    public CommonResult<List<NotifyDeliveryRespDTO>> delivery(NotifyDeliveryReqDTO reqDTO) {
        Map<Long, Boolean> read = new LinkedHashMap<>();
        for (NotifyMessageDO message : notifyMessageService.listDelivery(
                reqDTO.getTemplateCode(), reqDTO.getUserIds(), reqDTO.getAccessNumber())) {
            if (message.getUserId() == null) {
                continue;
            }
            read.merge(message.getUserId(), Boolean.TRUE.equals(message.getReadStatus()), (left, right) -> left || right);
        }
        List<NotifyDeliveryRespDTO> rows = new ArrayList<>();
        for (Map.Entry<Long, Boolean> entry : read.entrySet()) {
            NotifyDeliveryRespDTO row = new NotifyDeliveryRespDTO();
            row.setUserId(entry.getKey());
            row.setReadStatus(entry.getValue());
            rows.add(row);
        }
        return success(rows);
    }

}
