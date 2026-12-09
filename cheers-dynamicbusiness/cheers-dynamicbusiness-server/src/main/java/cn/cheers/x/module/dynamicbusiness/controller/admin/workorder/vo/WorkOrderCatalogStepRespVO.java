package cn.cheers.x.module.dynamicbusiness.controller.admin.workorder.vo;

import lombok.Data;

/**
 * 执行页已经勾过的一步。
 */
@Data
public class WorkOrderCatalogStepRespVO {

    private String stepCode;

    private Boolean completed;

    private Object resultJson;
}
