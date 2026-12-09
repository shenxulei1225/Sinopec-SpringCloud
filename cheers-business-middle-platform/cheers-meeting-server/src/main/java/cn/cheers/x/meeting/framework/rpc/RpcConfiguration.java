package cn.cheers.x.meeting.framework.rpc;

import cn.cheers.x.module.dynamicbusiness.api.datapermission.DutyPostUserRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.entity.EntityRpcApi;
import cn.cheers.x.system.api.notify.NotifyMessageSendApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/**
 * 会议服务要调用的远程接口。读预案、人员配置和人员档案用动态数据管理，发接入号用站内信。
 */
@Configuration(proxyBeanMethods = false)
@EnableFeignClients(clients = {
        EntityRpcApi.class,
        DutyPostUserRpcApi.class,
        NotifyMessageSendApi.class,
})
public class RpcConfiguration {
}
