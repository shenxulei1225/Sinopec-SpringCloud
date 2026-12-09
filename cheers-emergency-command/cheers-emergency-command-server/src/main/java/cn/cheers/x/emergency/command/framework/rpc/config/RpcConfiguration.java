package cn.cheers.x.emergency.command.framework.rpc.config;

import cn.cheers.x.module.dynamicbusiness.api.datapermission.DataScopeRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.DutyPostUserRpcApi;
import cn.cheers.x.system.api.notify.NoticeDispatchApi;
import cn.cheers.x.system.api.user.AdminUserApi;
import cn.cheers.x.module.dynamicbusiness.api.entity.EntityRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.location.LocationRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.operation.BusinessOperationRpcApi;
import cn.cheers.x.gis.api.GisProviderConnectionApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/**
 * 应急指挥调用的远程接口白名单。动态数据管理的窄接口，登录账号上的电话和邮箱，按业务配置发送的通知，以及 GIS 管理里的驾车密钥。
 */
@Configuration(value = "emergencyCommandRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {
        EntityRpcApi.class,
        BusinessOperationRpcApi.class,
        DataScopeRpcApi.class,
        DutyPostUserRpcApi.class,
        LocationRpcApi.class,
        AdminUserApi.class,
        NoticeDispatchApi.class,
        GisProviderConnectionApi.class,
})
public class RpcConfiguration {
}
