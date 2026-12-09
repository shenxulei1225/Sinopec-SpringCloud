package cn.cheers.x.workorder.service.order;

import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.framework.common.util.object.BeanUtils;
import cn.cheers.x.workorder.api.dto.WorkOrderCreateReqDTO;
import cn.cheers.x.workorder.controller.admin.vo.order.WorkOrderPageReqVO;
import cn.cheers.x.workorder.controller.admin.vo.order.WorkOrderRespVO;
import cn.cheers.x.workorder.controller.admin.vo.order.WorkOrderStepCompleteReqVO;
import cn.cheers.x.workorder.controller.admin.vo.order.WorkOrderStepResultRespVO;
import cn.cheers.x.workorder.dal.dataobject.WorkOrderDO;
import cn.cheers.x.workorder.dal.dataobject.WorkOrderStepResultDO;
import cn.cheers.x.workorder.dal.mysql.WorkOrderMapper;
import cn.cheers.x.workorder.dal.mysql.WorkOrderStepResultMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

import static cn.cheers.x.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.cheers.x.workorder.enums.ErrorCodeConstants.WORK_ORDER_NOT_EXISTS;
import static cn.cheers.x.workorder.enums.ErrorCodeConstants.WORK_ORDER_STATUS_ON_CATALOG;

/**
 * 工单过程服务。
 *
 * <p>管什么：读取旧工单表上已经留下的记录。</p>
 * <p>不管什么：派工建单、开工、完工、取消、认领、指定、新的步骤勾选。人要看的工单在工单目录。</p>
 * <p>禁止：再往旧工单表或旧步骤表写新数据；在这里组装工单目录。</p>
 */
@Service
@Validated
@Slf4j
public class WorkOrderServiceImpl implements WorkOrderService {

    @Resource
    private WorkOrderMapper workOrderMapper;
    @Resource
    private WorkOrderStepResultMapper workOrderStepResultMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createFromDispatch(WorkOrderCreateReqDTO reqDTO) {
        throw exception(WORK_ORDER_STATUS_ON_CATALOG);
    }

    @Override
    public WorkOrderRespVO getWorkOrder(Long id) {
        return convert(validateExists(id), true);
    }

    @Override
    public PageResult<WorkOrderRespVO> getWorkOrderPage(WorkOrderPageReqVO pageReqVO) {
        PageResult<WorkOrderDO> page = workOrderMapper.selectPage(pageReqVO);
        return new PageResult<>(page.getList().stream().map(row -> convert(row, false)).toList(), page.getTotal());
    }

    @Override
    public void start(Long id) {
        throw exception(WORK_ORDER_STATUS_ON_CATALOG);
    }

    @Override
    public void completeStep(Long id, String stepCode, WorkOrderStepCompleteReqVO reqVO) {
        throw exception(WORK_ORDER_STATUS_ON_CATALOG);
    }

    @Override
    public void complete(Long id) {
        throw exception(WORK_ORDER_STATUS_ON_CATALOG);
    }

    @Override
    public void cancel(Long id) {
        throw exception(WORK_ORDER_STATUS_ON_CATALOG);
    }

    @Override
    public void claim(Long id) {
        throw exception(WORK_ORDER_STATUS_ON_CATALOG);
    }

    @Override
    public void assign(Long id, Long assigneeUserId) {
        throw exception(WORK_ORDER_STATUS_ON_CATALOG);
    }

    private WorkOrderDO validateExists(Long id) {
        WorkOrderDO workOrder = workOrderMapper.selectById(id);
        if (workOrder == null) {
            throw exception(WORK_ORDER_NOT_EXISTS);
        }
        return workOrder;
    }

    private WorkOrderRespVO convert(WorkOrderDO workOrder, boolean withSteps) {
        WorkOrderRespVO respVO = BeanUtils.toBean(workOrder, WorkOrderRespVO.class);
        if (withSteps) {
            List<WorkOrderStepResultDO> results = workOrderStepResultMapper.selectListByWorkOrderId(workOrder.getId());
            respVO.setSteps(results.stream()
                    .map(row -> BeanUtils.toBean(row, WorkOrderStepResultRespVO.class))
                    .toList());
        }
        return respVO;
    }

}
