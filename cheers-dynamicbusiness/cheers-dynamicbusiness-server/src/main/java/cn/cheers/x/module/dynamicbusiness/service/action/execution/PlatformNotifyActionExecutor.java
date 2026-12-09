package cn.cheers.x.module.dynamicbusiness.service.action.execution;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityDO;
import cn.cheers.x.system.api.notify.NotifyMessageSendApi;
import cn.cheers.x.system.api.notify.dto.NotifySendSingleToUserReqDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 平台动作：发站内信给 Admin 用户。
 *
 * <p>管什么：型号 action_platform 的执行；参数要有 userId、templateCode。</p>
 * <p>不管什么：业务操作何时排队（invoke_action）；模板内容维护。</p>
 * <p>禁止：没有 userId/templateCode 时猜收件人或模板。</p>
 */
@Component
public class PlatformNotifyActionExecutor implements ActionExecutor {

    public static final String ACTION_MODEL = "action_platform";

    @Resource
    private NotifyMessageSendApi notifyMessageSendApi;

    @Override
    public boolean supports(String actionModelCode, String targetEntityTypeCode) {
        return ACTION_MODEL.equals(actionModelCode);
    }

    @Override
    public void execute(EntityDO action, long targetEntityId, Map<String, Object> parameters) {
        Map<String, Object> params = parameters == null ? Map.of() : parameters;
        Object userRaw = params.get("userId");
        if (!(userRaw instanceof Number number) || number.longValue() <= 0) {
            throw new ServiceException(400, "平台通知动作缺少收件人 userId");
        }
        String templateCode = text(params.get("templateCode"));
        if (!StringUtils.hasText(templateCode)) {
            templateCode = text(params.get("template_code"));
        }
        if (!StringUtils.hasText(templateCode)) {
            throw new ServiceException(400, "平台通知动作缺少 templateCode");
        }
        NotifySendSingleToUserReqDTO req = new NotifySendSingleToUserReqDTO();
        req.setUserId(number.longValue());
        req.setTemplateCode(templateCode.trim());
        Map<String, Object> templateParams = new LinkedHashMap<>();
        Object name = params.get("name");
        if (name != null) {
            templateParams.put("name", String.valueOf(name));
        }
        templateParams.put("targetEntityId", targetEntityId);
        if (action != null && StringUtils.hasText(action.getCode())) {
            templateParams.put("actionCode", action.getCode());
        }
        req.setTemplateParams(templateParams);
        notifyMessageSendApi.sendSingleMessageToAdmin(req).checkError();
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }
}
