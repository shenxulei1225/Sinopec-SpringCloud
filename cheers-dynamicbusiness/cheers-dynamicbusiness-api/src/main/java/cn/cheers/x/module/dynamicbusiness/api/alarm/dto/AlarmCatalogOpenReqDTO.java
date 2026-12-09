package cn.cheers.x.module.dynamicbusiness.api.alarm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 告警服务把一条新告警交给告警目录时带的内容。
 *
 * <p>告警类型编号必须是告警目录里的分类。旧告警类型表的编号对不上就拒绝。</p>
 */
@Data
public class AlarmCatalogOpenReqDTO {

    @NotNull
    private Long tenantId;

    /** 告警目录里的分类编号。 */
    @NotNull
    private Long categoryId;

    @NotBlank
    private String recordCode;

    @NotBlank
    private String name;

    @NotBlank
    private String level;

    private String content;

    @NotNull
    private Long deviceId;

    @NotNull
    private Long locationId;

    private String triggerValue;

    private String thresholdValue;

    /** 产生这条告警的规则。没有规则时为空。消除时靠它找回记录。 */
    private Long ruleId;
}
