package cn.cheers.x.module.dynamicbusiness.api.location;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.location.dto.LocationHitDTO;
import cn.cheers.x.module.dynamicbusiness.api.location.dto.LocationWithinReqDTO;
import cn.cheers.x.module.dynamicbusiness.service.location.LocationQueryService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 服务间按区域列记录。规则在 {@link LocationQueryService}。
 *
 * <p>不管什么：不在这里改数据范围，也不补坐标。
 */
@RestController
@Validated
public class LocationRpcApiImpl implements LocationRpcApi {

    @Resource
    private LocationQueryService locationQueryService;

    @Override
    public CommonResult<List<LocationHitDTO>> within(LocationWithinReqDTO req) {
        return success(locationQueryService.within(req));
    }
}
