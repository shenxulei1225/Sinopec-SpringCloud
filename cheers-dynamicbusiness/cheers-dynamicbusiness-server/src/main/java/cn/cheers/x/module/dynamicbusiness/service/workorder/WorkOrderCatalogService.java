package cn.cheers.x.module.dynamicbusiness.service.workorder;

import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogCompleteReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogCreateReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogPageReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo.WorkOrderCatalogRespVO;

/**
 * 工单目录的读取（写入已迁到业务操作）。
 *
 * 管什么：数据目录 work_order 的分页与详情。
 * 不管什么：领走、开工、完工、派工建单——那些走 BusinessOperationService。
 * 禁止：再按中文名称解析字段编码；再提供第二套写路径。
 */
public interface WorkOrderCatalogService {

    /** @deprecated 请走业务操作 create / 通用实体新建 */
    @Deprecated
    Long create(WorkOrderCatalogCreateReqVO reqVO);

    WorkOrderCatalogRespVO get(Long id);

    PageResult<WorkOrderCatalogRespVO> page(WorkOrderCatalogPageReqVO reqVO);

    /** @deprecated 请走业务操作 start */
    @Deprecated
    void start(Long id);

    /** @deprecated 请走业务操作 complete */
    @Deprecated
    void complete(WorkOrderCatalogCompleteReqVO reqVO);

    /** @deprecated 请走业务操作 claim */
    @Deprecated
    void claim(Long id);

    /** @deprecated 请走业务操作 assign */
    @Deprecated
    void assign(Long id, Long assigneeUserId);

    /** @deprecated 请走业务操作 release */
    @Deprecated
    void release(Long id);
}
