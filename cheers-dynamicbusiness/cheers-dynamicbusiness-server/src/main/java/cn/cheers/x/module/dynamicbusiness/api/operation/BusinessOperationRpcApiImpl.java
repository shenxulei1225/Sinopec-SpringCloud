package cn.cheers.x.module.dynamicbusiness.api.operation;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.operation.dto.BusinessOperationExecuteReqDTO;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 业务操作 RPC：只暴露可信入口 executeInternal。
 * <p>不管什么：页面授权核对（那是 execute）；操作定义配置。
 * <p>禁止：在这里再包一层 ensure 或猜默认操作编码。
 */
@RestController
@Validated
public class BusinessOperationRpcApiImpl implements BusinessOperationRpcApi {

    @Resource
    private BusinessOperationService businessOperationService;

    @Override
    public CommonResult<Boolean> executeInternal(BusinessOperationExecuteReqDTO req) {
        Map<String, Object> inputs = req.getInputs() == null ? Map.of() : req.getInputs();
        businessOperationService.executeInternal(
                req.getEntityTypeCode(), req.getEntityId(), req.getOperationCode(), inputs);
        return success(true);
    }
}
