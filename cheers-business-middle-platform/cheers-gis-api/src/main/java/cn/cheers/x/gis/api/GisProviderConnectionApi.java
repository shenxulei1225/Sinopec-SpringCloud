package cn.cheers.x.gis.api;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.gis.api.dto.DrivingMapCredentialDTO;
import cn.cheers.x.gis.enums.GisApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 地图服务连接里，给别的服务读的那一份。
 * 不管什么：不把天地图、Cesium 的浏览器令牌再发一遍。浏览器仍走 GIS 管理页那条列表。
 */
@FeignClient(name = GisApiConstants.NAME)
@Tag(name = "RPC 服务 - 地图服务连接")
public interface GisProviderConnectionApi {

    String PREFIX = GisApiConstants.PREFIX + "/provider-connection";

    /**
     * 当前客户在 GIS 管理里保存的驾车密钥。
     * 已保存百度就返回百度。只保存了高德就返回高德。都没有时 data 为空，调用方自己提示。
     */
    @GetMapping(PREFIX + "/driving-credential")
    @Operation(summary = "读取当前客户的驾车密钥")
    CommonResult<DrivingMapCredentialDTO> getDrivingCredential();
}
