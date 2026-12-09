package cn.cheers.x.module.dynamicbusiness.api.location;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.location.dto.LocationHitDTO;
import cn.cheers.x.module.dynamicbusiness.api.location.dto.LocationWithinReqDTO;
import cn.cheers.x.module.dynamicbusiness.enums.ApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 按区域列出已有坐标的记录。业务模块提交区域和目录，不自己算距离。
 *
 * <p>不管什么：地图镜头、轨迹、应急分组。
 * <p>禁止：没写坐标时编一个点。
 */
@FeignClient(name = ApiConstants.NAME)
@Tag(name = "RPC 服务 - 按区域列出记录")
public interface LocationRpcApi {

    String PREFIX = ApiConstants.DYNAMICBUSINESS_PREFIX + "/location";

    @PostMapping(PREFIX + "/within")
    @Operation(summary = "列出落在区域内、且登录人能看见的记录")
    CommonResult<List<LocationHitDTO>> within(@Valid @RequestBody LocationWithinReqDTO req);
}
