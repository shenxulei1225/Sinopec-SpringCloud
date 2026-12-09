package cn.cheers.x.module.dynamicbusiness.api.alarm.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 按设备和规则消除目录里还开着的告警。
 *
 * <p>没有对应记录时返回 false。不往旧告警表写。</p>
 */
@Data
public class AlarmCatalogSignalCloseReqDTO {

    @NotNull
    private Long tenantId;

    @NotNull
    private Long deviceId;

    @NotNull
    private Long ruleId;
}
