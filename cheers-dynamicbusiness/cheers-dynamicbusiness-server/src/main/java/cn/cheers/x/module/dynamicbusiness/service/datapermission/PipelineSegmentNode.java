package cn.cheers.x.module.dynamicbusiness.service.datapermission;

/**
 * 登录人能看的一条管线记录，带它在管线树上的上级编号。
 * parentId 为空表示它的上级不在这批结果里（管线根，或上级不在可见范围）。
 * catalogSort、catalogId 来自管线目录里绑着这条记录的分类，同级顺序与分类树一致：先 sort，再分类编号。
 * 没有绑分类时这两项为空，排在已绑定的后面，再按记录编号。不按名称排。
 * 数据页用它嵌成树。不负责判断哪一段被选中。
 */
public record PipelineSegmentNode(
        Long id,
        String name,
        Long parentId,
        Integer catalogSort,
        Long catalogId) {
}
