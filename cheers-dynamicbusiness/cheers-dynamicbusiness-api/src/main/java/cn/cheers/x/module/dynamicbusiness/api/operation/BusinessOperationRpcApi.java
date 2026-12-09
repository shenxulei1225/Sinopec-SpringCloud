package cn.cheers.x.module.dynamicbusiness.api.operation;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.operation.dto.BusinessOperationExecuteReqDTO;
import cn.cheers.x.module.dynamicbusiness.enums.ApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 业务操作跨模块 RPC。
 * <p>管什么：服务端可信调用 executeInternal（跳过页面与操作授权）。
 * <p>不管什么：前端按钮入口（走管理端 /dynamicbusiness/operation/execute）；实体普通字段读写。
 * <p>禁止：把本接口暴露成前端可调的管理端按钮路径；不得用它代替默认新建/修改/删除。
 */
@FeignClient(name = ApiConstants.NAME)
@Tag(name = "RPC 服务 - 业务操作")
public interface BusinessOperationRpcApi {

    String PREFIX = ApiConstants.DYNAMICBUSINESS_PREFIX + "/operation";

    /**
     * 可信服务间提交业务操作：只跑状态、条件、效果与写回，不核对页面授权。
     * <p>巡检任务模块改 manage_status / execution_status 时走这里。
     */
    @PostMapping(PREFIX + "/execute-internal")
    @Operation(summary = "可信服务间提交业务操作（跳过页面授权）")
    CommonResult<Boolean> executeInternal(@Valid @RequestBody BusinessOperationExecuteReqDTO req);
}
