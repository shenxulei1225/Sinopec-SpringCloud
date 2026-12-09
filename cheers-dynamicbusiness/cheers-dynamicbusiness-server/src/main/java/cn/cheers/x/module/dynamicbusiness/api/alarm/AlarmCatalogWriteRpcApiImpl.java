package cn.cheers.x.module.dynamicbusiness.api.alarm;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogOpenReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogOperateReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogRemindItemDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogRemindReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogSignalCloseReqDTO;
import cn.cheers.x.module.dynamicbusiness.dataprocess.AlarmRecordWriter;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import org.springframework.web.bind.annotation.RestController;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 告警目录写入 RPC。只转给告警目录写入。
 *
 * <p>禁止：在这里改用旧告警表，或猜一个告警分类。</p>
 */
@RestController
@Validated
public class AlarmCatalogWriteRpcApiImpl implements AlarmCatalogWriteRpcApi {

    @Resource
    private AlarmRecordWriter alarmRecordWriter;

    @Override
    public CommonResult<Long> open(AlarmCatalogOpenReqDTO req) {
        return success(alarmRecordWriter.open(
                req.getTenantId(),
                req.getCategoryId(),
                null,
                req.getRecordCode(),
                req.getName(),
                req.getLevel(),
                req.getContent(),
                req.getDeviceId(),
                req.getLocationId(),
                req.getTriggerValue(),
                req.getThresholdValue(),
                null,
                req.getRuleId()));
    }

    @Override
    public CommonResult<Boolean> operate(AlarmCatalogOperateReqDTO req) {
        alarmRecordWriter.operate(req.getTenantId(), req.getEntityId(), req.getOperationCode(), req.getNote());
        return success(true);
    }

    @Override
    public CommonResult<Boolean> signalClose(AlarmCatalogSignalCloseReqDTO req) {
        return success(alarmRecordWriter.closeBySignal(req.getTenantId(), req.getDeviceId(), req.getRuleId()));
    }

    @Override
    public CommonResult<List<AlarmCatalogRemindItemDTO>> remindOverdue(AlarmCatalogRemindReqDTO req) {
        return success(alarmRecordWriter.remindOverdue(
                req.getTenantId(), req.getLevel(), req.getOlderThanMinutes()));
    }
}
