package cn.cheers.x.module.dynamicbusiness.controller.admin.quant;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.service.quant.QuantFinancialSyncLauncher;
import cn.cheers.x.module.dynamicbusiness.service.quant.QuantSyncStatus;
import cn.cheers.x.module.dynamicbusiness.service.quant.QuantSyncStatusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 行情中心同步进度。
 * 负责：点「同步数据」后，财报停住就重新拉起，并返回三行进度。
 * 不管什么：不在这里写入财报。写入由补数程序完成。打开行情中心不调用。
 * 禁止：财报补数还在跑时再开一遍。
 */
@Tag(name = "管理后台 - 量化选股同步进度")
@RestController
@RequestMapping("/dynamicbusiness/quant-sync")
public class QuantSyncController {

    @Resource
    private QuantSyncStatusService quantSyncStatusService;

    @Resource
    private QuantFinancialSyncLauncher quantFinancialSyncLauncher;

    @PostMapping("/start")
    @Operation(summary = "财报停住时重新开始同步")
    @PreAuthorize("@catalogAccess.allow('quant_security', 'quant_security', 'query')")
    public CommonResult<QuantSyncStatus> start() {
        quantFinancialSyncLauncher.startIfStopped();
        return success(quantSyncStatusService.status());
    }

    @GetMapping("/status")
    @Operation(summary = "读取行情同步进度")
    @PreAuthorize("@catalogAccess.allow('quant_security', 'quant_security', 'query')")
    public CommonResult<QuantSyncStatus> status() {
        return success(quantSyncStatusService.status());
    }
}
