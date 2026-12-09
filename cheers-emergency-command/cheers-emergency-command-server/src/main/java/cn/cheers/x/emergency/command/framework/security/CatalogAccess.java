package cn.cheers.x.emergency.command.framework.security;

import cn.cheers.x.module.dynamicbusiness.api.datapermission.DataScopeRpcApi;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 指挥接口上的目录权限，给 {@code @PreAuthorize} 用。
 *
 * <p>管什么：问动态数据管理「登录人在应急事件这本目录上有没有这项授权」，和数据管理页面是同一套授权。
 * <p>不管什么：授权怎么配置；记录能不能看见（按编号取事件时另由动态数据管理核对）。
 * <p>禁止：接口调不通时放行。
 */
@Component("catalogAccess")
public class CatalogAccess {

    @Resource
    private DataScopeRpcApi dataScopeRpcApi;

    public boolean allow(String registryCode, String operation) {
        return Boolean.TRUE.equals(dataScopeRpcApi.allowCatalog(registryCode, operation).getCheckedData());
    }
}
