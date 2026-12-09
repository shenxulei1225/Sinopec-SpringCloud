package cn.cheers.x.module.dynamicbusiness.api.workorder.dto;

import lombok.Data;

/**
 * 排程派工、消缺派工交给工单目录新建时带的内容。
 *
 * <p>没有工单状态。状态由工单目录默认「新建」写成已派工。</p>
 */
@Data
public class WorkOrderCatalogCreateReqDTO {

    /** 业务域，例如 inspection、corrective。对不上已有工单型号则拒绝。 */
    private String scope;

    /** 工单标题，人在工单目录里看到的名称。 */
    private String title;

    /** 派单班组。必填，不填则这张单建不出来。 */
    private Long assigneeTeamId;

    /** 所属场站。必填，工单目录按场站列出。 */
    private Long facilityId;

    /** 关联设备。可空。 */
    private Long assetId;

    /** 设备类型编码。可空；有设备编号时缺省按设备。 */
    private String assetTypeCode;

    /** 工单内容。可空。 */
    private String workContent;

    /**
     * 现场作业标准的步骤列表（JSON 数组）。可空。
     * 空则这张工单没有可勾步骤。调用方不在这里编步骤。
     */
    private String stepSnapshotJson;
}
