package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 把这一次调拨清单写到事件上。不扣数量。
 */
@Data
public class DispatchPlanSaveReqVO {

    @Schema(description = "事件编号")
    @NotBlank
    private String eventId;

    @Schema(description = "还没出库的调拨行。已出库的行由服务留下，不能在这里改数量")
    private List<Map<String, Object>> orders = new ArrayList<>();
}
