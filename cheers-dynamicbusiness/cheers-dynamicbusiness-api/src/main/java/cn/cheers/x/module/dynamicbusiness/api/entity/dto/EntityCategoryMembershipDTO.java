package cn.cheers.x.module.dynamicbusiness.api.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 一本目录的分类树，以及每条记录归在哪些分类下。
 *
 * <p>分类只含启用的节点，不含根节点（根节点就是目录本身）。紧挨根节点的分类 parentId 为空。
 * 归类只算「归到分类下」这一种关系，不算分类本身就是一条记录的绑定。没归类的记录不出现在 categoryIdsByEntity 里。</p>
 */
@Schema(description = "RPC 服务 - 目录分类树与记录归类")
@Data
public class EntityCategoryMembershipDTO {

    @Schema(description = "分类节点，按分类树先序排列")
    private List<Node> categories = new ArrayList<>();

    @Schema(description = "记录编号 → 它归在的分类编号，按分类树先序排列")
    private Map<Long, List<Long>> categoryIdsByEntity = new LinkedHashMap<>();

    @Schema(description = "分类节点")
    @Data
    public static class Node {

        @Schema(description = "分类编号")
        private Long id;

        @Schema(description = "上级分类编号；紧挨根节点时为空")
        private Long parentId;

        @Schema(description = "分类名称")
        private String name;
    }
}
