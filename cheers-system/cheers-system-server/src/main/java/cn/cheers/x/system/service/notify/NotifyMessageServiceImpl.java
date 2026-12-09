package cn.cheers.x.system.service.notify;

import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.system.controller.admin.notify.vo.message.NotifyMessageMyPageReqVO;
import cn.cheers.x.system.controller.admin.notify.vo.message.NotifyMessagePageReqVO;
import cn.cheers.x.system.dal.dataobject.notify.NotifyMessageDO;
import cn.cheers.x.system.dal.dataobject.notify.NotifyTemplateDO;
import cn.cheers.x.system.dal.mysql.notify.NotifyMessageMapper;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.annotation.Resource;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 站内信 Service 实现类
 *
 * @author xrcoder
 */
@Service
@Validated
public class NotifyMessageServiceImpl implements NotifyMessageService {

    @Resource
    private NotifyMessageMapper notifyMessageMapper;

    @Override
    public Long createNotifyMessage(Long userId, Integer userType,
                                    NotifyTemplateDO template, String templateContent, Map<String, Object> templateParams) {
        NotifyMessageDO message = new NotifyMessageDO().setUserId(userId).setUserType(userType)
                .setTemplateId(template.getId()).setTemplateCode(template.getCode())
                .setTemplateType(template.getType()).setTemplateNickname(template.getNickname())
                .setTemplateContent(templateContent).setTemplateParams(templateParams).setReadStatus(false);
        notifyMessageMapper.insert(message);
        return message.getId();
    }

    @Override
    public PageResult<NotifyMessageDO> getNotifyMessagePage(NotifyMessagePageReqVO pageReqVO) {
        return notifyMessageMapper.selectPage(pageReqVO);
    }

    @Override
    public PageResult<NotifyMessageDO> getMyMyNotifyMessagePage(NotifyMessageMyPageReqVO pageReqVO, Long userId, Integer userType) {
        return notifyMessageMapper.selectPage(pageReqVO, userId, userType);
    }

    @Override
    public NotifyMessageDO getNotifyMessage(Long id) {
        return notifyMessageMapper.selectById(id);
    }

    @Override
    public List<NotifyMessageDO> getUnreadNotifyMessageList(Long userId, Integer userType, Integer size) {
        return notifyMessageMapper.selectUnreadListByUserIdAndUserType(userId, userType, size);
    }

    @Override
    public Long getUnreadNotifyMessageCount(Long userId, Integer userType) {
        return notifyMessageMapper.selectUnreadCountByUserIdAndUserType(userId, userType);
    }

    @Override
    public int updateNotifyMessageRead(Collection<Long> ids, Long userId, Integer userType) {
        return notifyMessageMapper.updateListRead(ids, userId, userType);
    }

    @Override
    public int updateAllNotifyMessageRead(Long userId, Integer userType) {
        return notifyMessageMapper.updateListRead(userId, userType);
    }

    @Override
    public List<NotifyMessageDO> listDelivery(String templateCode, Collection<Long> userIds, String accessNumber) {
        if (templateCode == null || templateCode.isBlank() || userIds == null || userIds.isEmpty()
                || accessNumber == null || accessNumber.isBlank()) {
            return List.of();
        }
        List<NotifyMessageDO> matched = new java.util.ArrayList<>();
        for (NotifyMessageDO message : notifyMessageMapper.selectByTemplateAndUsers(templateCode, userIds)) {
            Object number = message.getTemplateParams() == null ? null : message.getTemplateParams().get("accessNumber");
            if (number != null && accessNumber.equals(String.valueOf(number).trim())) {
                matched.add(message);
            }
        }
        return matched;
    }

}
