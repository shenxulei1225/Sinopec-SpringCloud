package cn.cheers.x.emergency.command.service;

/**
 * 一起事件落到哪一个组织，用来和任职对照。
 *
 * 管什么：从场站或管线已经写下的所属组织往上，先取所属单位，没有再取公司，再取集团。
 * 不管什么：不看组织节点自己的名称。名称是用户起的，可能是作业区、项目部。
 * 禁止：沿场站挂着的多条管线再算一家单位。
 */
final class EmergencyUnitAnchor {

    private EmergencyUnitAnchor() {
    }

    /** 往上走时先记下的所属单位。没有所属单位就用公司。再没有就用集团。都没有则返回 null。 */
    static Long choose(Long unitId, Long companyId, Long groupId) {
        if (unitId != null) {
            return unitId;
        }
        if (companyId != null) {
            return companyId;
        }
        return groupId;
    }
}
