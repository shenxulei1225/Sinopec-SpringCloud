package cn.cheers.x.module.dynamicbusiness.api.alarm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 找出某一级别里超时仍未处理的告警，并在目录上留下超时提醒。
 *
 * <p>处理状态保持未处理。不另记一份升级状态。</p>
 */
@Data
public class AlarmCatalogRemindReqDTO {

    @NotNull
    private Long tenantId;

    /** 告警级别，与目录里 alarm_level 的取值一致。 */
    @NotBlank
    private String level;

    /** 超过这么多分钟仍是未处理，才提醒。 */
    @NotNull
    private Integer olderThanMinutes;
}
