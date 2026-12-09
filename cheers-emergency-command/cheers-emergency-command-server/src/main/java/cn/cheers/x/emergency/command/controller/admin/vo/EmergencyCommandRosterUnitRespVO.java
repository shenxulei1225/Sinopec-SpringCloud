package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "可以配置应急指挥人员的管理单元")
@Data
public class EmergencyCommandRosterUnitRespVO {

    @Schema(description = "目录编码。组织是 organization，场站是 facility")
    private String registry;

    @Schema(description = "这一条记录的编号")
    private Long id;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "机构层级里设的集团、公司、所属单位，或场站")
    private String kind;
}
