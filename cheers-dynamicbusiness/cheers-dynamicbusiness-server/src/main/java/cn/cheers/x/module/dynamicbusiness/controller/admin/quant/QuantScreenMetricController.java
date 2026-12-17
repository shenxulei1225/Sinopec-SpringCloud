package cn.cheers.x.module.dynamicbusiness.controller.admin.quant;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.service.quant.QuantScreenMetricService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 把已有股票的筛选数补齐一次。
 * 负责：提供一次明确的补齐入口。
 * 不管什么：打开选股页不调用这里。
 * 禁止：要求股票目录的修改权限。这个入口只要求能查看股票。
 */
@Tag(name = "管理后台 - 量化选股筛选数")
@RestController
@RequestMapping("/dynamicbusiness/quant-screen-metric")
public class QuantScreenMetricController {

    @Resource
    private QuantScreenMetricService quantScreenMetricService;

    @PostMapping("/rebuild")
    @Operation(summary = "补齐已有股票上的筛选数")
    @PreAuthorize("@catalogAccess.allow('quant_security', 'quant_security', 'query')")
    public CommonResult<Map<String, Integer>> rebuild() {
        return success(Map.of("updated", quantScreenMetricService.rebuildAll()));
    }
}
