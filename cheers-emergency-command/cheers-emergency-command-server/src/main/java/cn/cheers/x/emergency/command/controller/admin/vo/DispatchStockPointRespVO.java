package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 一个存放点上还能调的物资。每一件都指回原来的设备或站内应急资源。
 */
@Data
public class DispatchStockPointRespVO {

    @Schema(description = "存放点编号。同一位置合成一处")
    private Integer id;

    @Schema(description = "存放点名称")
    private String name;

    @Schema(description = "仓库或场站")
    private String place;

    private Double longitude;

    private Double latitude;

    private List<Stock> stocks = new ArrayList<>();

    /** 这处的一种物资。 */
    @Data
    public static class Stock {
        private String materialCode;
        private String materialName;
        private Integer quantity;
        private List<Unit> units = new ArrayList<>();
    }

    /** 数量落在哪一条原记录上。 */
    @Data
    public static class Unit {
        private Long recordId;
        private String source;
        private Integer quantity;
    }
}
