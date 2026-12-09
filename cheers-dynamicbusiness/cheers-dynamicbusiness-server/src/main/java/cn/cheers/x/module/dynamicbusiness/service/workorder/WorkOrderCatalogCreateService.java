package cn.cheers.x.module.dynamicbusiness.service.workorder;

import cn.cheers.x.module.dynamicbusiness.api.workorder.dto.WorkOrderCatalogCreateReqDTO;

/**
 * 排程派工、消缺派工在工单目录里新建一条。
 *
 * <p>管什么：按业务域找到已有工单型号，再走通用实体新建。默认「新建」把状态写成已派工。</p>
 * <p>不管什么：开工、完工、认领、指定。</p>
 * <p>禁止：这里写入工单状态；没有班组或场站时编一个；对不上型号时改成别的型号。</p>
 */
public interface WorkOrderCatalogCreateService {

    /**
     * 新建工单目录记录，返回这条记录的编号。
     * 请求里没有状态。状态由默认「新建」的效果写入。
     */
    Long create(WorkOrderCatalogCreateReqDTO req);
}
