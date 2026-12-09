package cn.cheers.x.module.dynamicbusiness.api.alarm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 告警服务对一条目录记录做确认、处理或关闭。
 *
 * <p>操作编码只允许目录上已有的 mark_handling、close。说明写入该操作的 note。</p>
 */
@Data
public class AlarmCatalogOperateReqDTO {

    @NotNull
    private Long tenantId;

    @NotNull
    private Long entityId;

    /** mark_handling 或 close。 */
    @NotBlank
    private String operationCode;

    private String note;
}
