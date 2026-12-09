package cn.cheers.x.module.dynamicbusiness.api.workorder;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.workorder.dto.WorkOrderCatalogCreateReqDTO;
import cn.cheers.x.module.dynamicbusiness.enums.ApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 工单目录新建的跨模块入口。
 *
 * <p>管什么：排程派工、消缺派工在工单目录里新建一条。</p>
 * <p>不管什么：开工、完工、认领、指定。那些走已有记录上的业务操作。</p>
 * <p>禁止：用这个接口改状态；调用方自己写已派工。</p>
 */
@FeignClient(name = ApiConstants.NAME)
@Tag(name = "RPC 服务 - 工单目录新建")
public interface WorkOrderCatalogWriteRpcApi {

    String PREFIX = ApiConstants.DYNAMICBUSINESS_PREFIX + "/work-order-catalog";

    /**
     * 按业务域新建工单目录记录。默认「新建」把状态写成已派工。
     */
    @PostMapping(PREFIX + "/create")
    @Operation(summary = "派工写入工单目录")
    CommonResult<Long> create(@Valid @RequestBody WorkOrderCatalogCreateReqDTO req);
}
