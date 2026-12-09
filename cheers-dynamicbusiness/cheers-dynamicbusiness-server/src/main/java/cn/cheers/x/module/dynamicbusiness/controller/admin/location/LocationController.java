package cn.cheers.x.module.dynamicbusiness.controller.admin.location;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.location.dto.LocationHitDTO;
import cn.cheers.x.module.dynamicbusiness.api.location.dto.LocationWithinReqDTO;
import cn.cheers.x.module.dynamicbusiness.service.location.LocationQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 页面按区域列出已有坐标的记录。
 *
 * 管什么：接收目录和区域，返回这份查询的结果。
 * 不管什么：不在页面这一层再滤一遍数据范围。范围在查询里按目录收窄。
 */
@Tag(name = "管理后台 - 按区域列出记录")
@RestController
@RequestMapping("/dynamicbusiness/location")
public class LocationController {

    @Resource
    private LocationQueryService locationQueryService;

    @PostMapping("/within")
    @Operation(summary = "列出落在区域内的记录")
    @PreAuthorize("isAuthenticated()")
    public CommonResult<List<LocationHitDTO>> within(@Valid @RequestBody LocationWithinReqDTO req) {
        return success(locationQueryService.within(req));
    }
}
