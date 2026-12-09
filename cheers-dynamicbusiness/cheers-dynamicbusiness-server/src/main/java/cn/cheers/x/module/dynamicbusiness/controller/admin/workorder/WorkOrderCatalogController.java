package cn.cheers.x.module.dynamicbusiness.controller.admin.workorder;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogPageReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderStepCompleteReqVO;
import cn.cheers.x.module.dynamicbusiness.service.workorder.WorkOrderCatalogService;
import cn.cheers.x.module.dynamicbusiness.service.workorder.WorkOrderStepCheckService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 工单中心读取数据目录里的工单。
 *
 * 管什么：列表、详情，以及执行页把一步勾进这条记录。
 * 不管什么：新建、开工、完工、领走、转交——那些走业务操作 /dynamicbusiness/operation/execute。
 * 禁止：把步骤勾选再写到旧工单步骤表。
 */
@Tag(name = "管理后台 - 工单目录")
@RestController
@RequestMapping("/dynamicbusiness/work-order-record")
@Validated
public class WorkOrderCatalogController {

    @Resource
    private WorkOrderCatalogService workOrderCatalogService;
    @Resource
    private WorkOrderStepCheckService workOrderStepCheckService;

    @GetMapping("/get")
    @Operation(summary = "读取一条工单目录记录")
    @PreAuthorize("@pageAccess.allowAny('view', 'work-order-center', 'work-order-execute')")
    public CommonResult<WorkOrderCatalogRespVO> get(@RequestParam("id") Long id) {
        return success(workOrderCatalogService.get(id));
    }

    @GetMapping("/page")
    @Operation(summary = "按业务域和场站列出工单")
    @PreAuthorize("@pageAccess.allow(T(Boolean).TRUE.equals(#reqVO.forExecutor) ? 'work-order-execute' : 'work-order-center', 'view')")
    public CommonResult<PageResult<WorkOrderCatalogRespVO>> page(@Valid WorkOrderCatalogPageReqVO reqVO) {
        return success(workOrderCatalogService.page(reqVO));
    }

    @PostMapping("/{id}/steps/{stepCode}/complete")
    @Operation(summary = "把一步勾进这张工单")
    @PreAuthorize("@pageAccess.allowAny('view', 'work-order-center', 'work-order-execute')")
    public CommonResult<Boolean> completeStep(@PathVariable("id") Long id,
                                              @PathVariable("stepCode") String stepCode,
                                              @RequestBody(required = false) WorkOrderStepCompleteReqVO req) {
        workOrderStepCheckService.complete(id, stepCode, req == null ? null : req.getResultJson());
        return success(true);
    }
}
