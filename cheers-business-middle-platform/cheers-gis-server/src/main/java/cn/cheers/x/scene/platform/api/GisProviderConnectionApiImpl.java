package cn.cheers.x.scene.platform.api;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.gis.api.GisProviderConnectionApi;
import cn.cheers.x.gis.api.dto.DrivingMapCredentialDTO;
import cn.cheers.x.scene.platform.service.basemap.GisProviderConnectionQueryService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 给应急指挥读取 GIS 管理里已保存的驾车密钥。
 * 不管什么：不在这里保存密钥，也不把密钥写进日志。
 */
@RestController
@Validated
public class GisProviderConnectionApiImpl implements GisProviderConnectionApi {

    @Resource
    private GisProviderConnectionQueryService connectionQueryService;

    @Override
    public CommonResult<DrivingMapCredentialDTO> getDrivingCredential() {
        return success(connectionQueryService.drivingCredential());
    }
}
