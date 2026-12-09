package cn.cheers.x.alarm.service.alarm;

import cn.cheers.x.alarm.dal.dataobject.AlarmDO;
import cn.cheers.x.module.dynamicbusiness.api.entity.EntityRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 按告警编号读告警目录里的那条记录，拼成发通知、执行联动要用的告警信息。
 *
 * <p>管什么：人看到的告警在动态数据管理的告警目录。通知和联动拿到的告警编号就是目录记录的编号。</p>
 * <p>不管什么：告警的处理状态。状态只由目录上的业务操作改。
 * 告警类型挂在目录分类上，不在记录字段里，这里不带类型编号，也不猜。</p>
 * <p>禁止：把拼出来的对象写进告警服务自己的告警表；目录里没有这条时编一条。</p>
 */
@Component
public class AlarmCatalogReader {

    static final String CATALOG = "alarm";

    @Resource
    private EntityRpcApi entityRpcApi;

    /**
     * @return 目录里有这条时返回只用于通知和联动的告警信息；没有时返回 null，由调用方报「告警不存在」
     */
    public AlarmDO read(Long alarmId) {
        if (alarmId == null) {
            return null;
        }
        EntityRespDTO entity = entityRpcApi.getEntity(alarmId, CATALOG).getCheckedData();
        if (entity == null || entity.getId() == null) {
            return null;
        }
        Map<String, Object> base = entity.getBaseFields() == null ? Map.of() : entity.getBaseFields();
        Map<String, Object> custom = entity.getCustomFields() == null ? Map.of() : entity.getCustomFields();
        AlarmDO alarm = new AlarmDO();
        alarm.setId(entity.getId());
        alarm.setAlarmCode(text(base.get("code")));
        alarm.setAlarmTypePath(text(base.get("name")));
        alarm.setAlarmLevel(text(custom.get("alarm_level")));
        alarm.setAlarmContent(text(custom.get("alarm_content")));
        String device = text(custom.get("alarm_device"));
        alarm.setDeviceName(device);
        alarm.setDeviceId(parseId(device));
        alarm.setLocationName(text(custom.get("alarm_location")));
        alarm.setTriggerValue(text(custom.get("alarm_trigger_value")));
        alarm.setThresholdValue(text(custom.get("alarm_threshold")));
        alarm.setCreateTime(entity.getCreateTime());
        return alarm;
    }

    private static String text(Object raw) {
        return raw == null ? null : String.valueOf(raw).trim();
    }

    /** 目录里的设备存的是设备编号的文字。不是数字时不填编号，不猜设备。 */
    private static Long parseId(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
