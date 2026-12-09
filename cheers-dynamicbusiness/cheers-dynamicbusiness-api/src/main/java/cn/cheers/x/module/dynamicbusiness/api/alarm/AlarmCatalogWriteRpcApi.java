package cn.cheers.x.module.dynamicbusiness.api.alarm;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogOpenReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogOperateReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogRemindItemDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogRemindReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogSignalCloseReqDTO;
import cn.cheers.x.module.dynamicbusiness.enums.ApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;

import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 新告警写入告警目录。
 *
 * <p>管什么：打开目录记录；确认、处理、关闭；按信号消除；对超时仍未处理的记录做超时提醒。</p>
 * <p>不管什么：告警服务自己的历史查询。</p>
 * <p>禁止：调用方再写一份同样含义的处理状态。</p>
 */
@FeignClient(name = ApiConstants.NAME)
@Tag(name = "RPC 服务 - 告警目录写入")
public interface AlarmCatalogWriteRpcApi {

    String PREFIX = ApiConstants.DYNAMICBUSINESS_PREFIX + "/alarm-catalog";

    @PostMapping(PREFIX + "/open")
    @Operation(summary = "在告警目录打开一条告警")
    CommonResult<Long> open(@Valid @RequestBody AlarmCatalogOpenReqDTO req);

    @PostMapping(PREFIX + "/operate")
    @Operation(summary = "对目录告警做确认、处理或关闭")
    CommonResult<Boolean> operate(@Valid @RequestBody AlarmCatalogOperateReqDTO req);

    @PostMapping(PREFIX + "/signal-close")
    @Operation(summary = "按设备和规则消除目录告警")
    CommonResult<Boolean> signalClose(@Valid @RequestBody AlarmCatalogSignalCloseReqDTO req);

    @PostMapping(PREFIX + "/remind-overdue")
    @Operation(summary = "对超时仍未处理的目录告警做超时提醒")
    CommonResult<List<AlarmCatalogRemindItemDTO>> remindOverdue(@Valid @RequestBody AlarmCatalogRemindReqDTO req);
}
