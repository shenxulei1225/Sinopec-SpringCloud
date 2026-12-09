package cn.cheers.x.bpm.api.event;

import cn.cheers.x.bpm.framework.flowable.core.util.BpmHttpRequestUtils;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.client.RestTemplate;

/**
 * 作业许可审批结果：由 bpm-server 转发到 dynamicbusiness-server。
 */
public class WorkPermitAuditStatusListener extends BpmProcessInstanceStatusEventListener {

    @Resource
    private RestTemplate loadBalancedRestTemplate;

    @Override
    public String getProcessDefinitionKey() {
        return "work-permit-audit";
    }

    @Override
    public void onEvent(@RequestBody @Valid BpmProcessInstanceStatusEvent event) {
        BpmHttpRequestUtils.executeBpmHttpRequest(event,
                "http://dynamicbusiness-server/rpc-api/dynamicbusiness/work-permit/update-audit-status",
                loadBalancedRestTemplate);
    }
}
