package cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo;

import lombok.Data;

/**
 * 执行页勾选一步时带上的结果。可以不填。
 */
@Data
public class WorkOrderStepCompleteReqVO {

    private Object resultJson;
}
