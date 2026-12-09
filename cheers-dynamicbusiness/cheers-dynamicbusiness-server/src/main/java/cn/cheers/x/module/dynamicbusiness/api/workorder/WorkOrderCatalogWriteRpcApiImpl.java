package cn.cheers.x.module.dynamicbusiness.api.workorder;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.workorder.dto.WorkOrderCatalogCreateReqDTO;
import cn.cheers.x.module.dynamicbusiness.service.workorder.WorkOrderCatalogCreateService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 工单目录新建 RPC。只转给目录创建服务。
 *
 * <p>禁止：在这里补班组、补场站，或写入工单状态。</p>
 */
@RestController
@Validated
public class WorkOrderCatalogWriteRpcApiImpl implements WorkOrderCatalogWriteRpcApi {

    @Resource
    private WorkOrderCatalogCreateService workOrderCatalogCreateService;

    @Override
    public CommonResult<Long> create(WorkOrderCatalogCreateReqDTO req) {
        return success(workOrderCatalogCreateService.create(req));
    }
}
