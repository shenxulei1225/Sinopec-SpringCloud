package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 指挥页「预案资源对照」：这起事件所选预案的资源要求，和事件所属场站里已有的站内应急资源对在一起。
 * notice 不为空时，页面先显示这句提示。现有和缺口算不出来时为空，不填零。
 */
@Data
public class EmergencyResourceGapRespVO {

    @Schema(description = "事件研判时选定的预案编号。还没选时为空")
    private String planId;

    @Schema(description = "预案名称")
    private String planName;

    @Schema(description = "事件所属场站的编号。读不到时为空")
    private Long facilityId;

    @Schema(description = "整块的提示：还没选预案、预案没写资源要求、读不到所属场站。没有问题时为空")
    private String notice;

    @Schema(description = "资源要求逐行对照，顺序与预案上一致")
    private List<Row> rows = new ArrayList<>();

    @Data
    public static class Row {

        @Schema(description = "资源类型（站内应急资源的分类编号）")
        private Long categoryId;

        @Schema(description = "资源类型名称。分类已删除时为空")
        private String categoryName;

        @Schema(description = "应有：资源要求上的数量")
        private Double required;

        @Schema(description = "单位，只用来显示")
        private String unit;

        @Schema(description = "现有：所属场站里归在这个资源类型或其下级分类的记录的可用数量之和。算不出时为空")
        private Double existing;

        @Schema(description = "缺口：应有减现有，不缺时为 0。算不出时为空")
        private Double gap;

        @Schema(description = "归在这个资源类型下、但没填可用数量的记录件数。算不出时为空")
        private Integer unfilledCount;

        @Schema(description = "这一行的提示，例如资源类型不存在。没有问题时为空")
        private String notice;
    }
}
