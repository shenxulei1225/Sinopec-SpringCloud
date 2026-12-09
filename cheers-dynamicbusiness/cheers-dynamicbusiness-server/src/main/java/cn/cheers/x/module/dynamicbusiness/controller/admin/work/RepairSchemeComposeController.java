package cn.cheers.x.module.dynamicbusiness.controller.admin.work;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.service.work.RepairSchemeComposeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 抢修方案选用标准作业。
 *
 * 管什么：接收选中的标准作业，或接收介质、吊装、进罐后按已发布流程生成草稿。
 * 不管什么：不在这里改审批状态，也不另造许可证类型。不填写事故概况。
 */
@Tag(name = "管理后台 - 抢修方案选用标准作业")
@RestController
@RequestMapping("/dynamicbusiness/repair-scheme")
public class RepairSchemeComposeController {

    @Resource
    private RepairSchemeComposeService repairSchemeComposeService;

    @PostMapping("/generate")
    @Operation(summary = "按已发布的抢修流程生成方案草稿")
    @PreAuthorize("isAuthenticated()")
    public CommonResult<String> generate(@Valid @RequestBody RepairSchemeGenerateReqVO req) {
        long schemeId = repairSchemeComposeService.generate(
                req.getEventId(), req.getMedium(), req.isLift(), req.isConfined(),
                req.isRush(), req.getHoldersByKind());
        return success(String.valueOf(schemeId));
    }

    @PostMapping("/compose")
    @Operation(summary = "选用标准作业，抢维时准备许可草稿")
    @PreAuthorize("isAuthenticated()")
    public CommonResult<List<String>> compose(@Valid @RequestBody RepairSchemeComposeReqVO req) {
        return success(repairSchemeComposeService.compose(
                req.getSchemeId(), req.getStandardWorkIds(), req.isRush(), req.getHoldersByKind()));
    }

    @PostMapping("/approve")
    @Operation(summary = "通过抢修方案，不改许可")
    @PreAuthorize("isAuthenticated()")
    public CommonResult<Boolean> approve(@RequestParam("schemeId") long schemeId) {
        repairSchemeComposeService.approveScheme(schemeId);
        return success(true);
    }

    @PostMapping("/approve-rush")
    @Operation(summary = "一次性通过方案和当时的许可草稿")
    @PreAuthorize("isAuthenticated()")
    public CommonResult<Boolean> approveRush(@RequestParam("schemeId") long schemeId) {
        repairSchemeComposeService.approveRush(schemeId);
        return success(true);
    }
}
