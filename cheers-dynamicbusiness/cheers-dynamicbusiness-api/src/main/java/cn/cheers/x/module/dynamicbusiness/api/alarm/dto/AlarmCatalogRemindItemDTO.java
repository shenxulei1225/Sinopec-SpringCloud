package cn.cheers.x.module.dynamicbusiness.api.alarm.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 刚被超时提醒过的一条告警目录记录。用来发通知，不代表另一份告警账。
 */
@Data
public class AlarmCatalogRemindItemDTO {

    private Long id;

    private String code;

    private String name;

    private String level;

    private String content;

    private String device;

    private String location;

    private LocalDateTime createTime;
}
