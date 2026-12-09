package cn.cheers.x.module.dynamicbusiness.api.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 跨模块按字段等值分页：和数据页列表同一条查数，返回每条的完整详情（两袋字段都在）。
 *
 * <p>负责：底座类型、字段等值条件（自定义字段和基础字段都可以）、分页。</p>
 * <p>不负责：数据范围以外的权限、关键词、排序。字段没开「可筛选」时按数据页同样的规则处理。</p>
 */
@Schema(description = "RPC 服务 - 按字段等值分页")
@Data
public class EntityFieldPageReqDTO {

    @Schema(description = "底座类型编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String entityTypeCode;

    @Schema(description = "字段等值条件，键为字段编码")
    private Map<String, Object> fieldEquals = new LinkedHashMap<>();

    @Schema(description = "页码，从 1 开始")
    private Integer pageNo = 1;

    @Schema(description = "每页条数")
    private Integer pageSize = 10;
}
