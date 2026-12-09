package cn.cheers.x.module.platform.contract.dto.schedule;

import cn.cheers.x.module.platform.contract.dto.work.SourceInstanceRefDTO;
import cn.cheers.x.module.platform.contract.dto.work.WorkItemDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 排程运行请求（Phase 1 编排入口使用）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleRunRequest {

    private String contractVersion;
    private String entityTypeCode;
    private List<WorkItemDTO> workItems;
    /** Phase 3：L1 实例引用；与 workItems 二选一，由编排按 binding.mappingProfileIds 解析 */
    private List<SourceInstanceRefDTO> sourceInstances;
    private SchedulingSpecDTO schedulingSpec;
    private String orchestrationRef;
    /** Phase 2：已发布策略集 id；与 schedulingSpec 二选一，run 时解析为快照 */
    private String policySetId;
    private String policySnapshotId;

    /**
     * 排程落库成功后是否派工生成工单；默认 false。
     */
    @Builder.Default
    private Boolean dispatchWorkOrders = false;
    /**
     * 派工写入工单目录的班组。勾了派工就必须带，不带则派工失败。
     */
    private Long assigneeTeamId;
    /**
     * 派工写入工单目录的场站。调用方已经知道场站时放在这里。
     * 不填时仍可从工作项载荷里的 facilityId 读取。两处都没有则派工失败。
     */
    private Long facilityId;
    /** 业务域范围（scope），如 inspection */
    private String scope;
    /** 现场作业标准 ID；显式传入时优先于绑定解析 */
    private Long fieldWorkStandardId;
    /** 绑定解析用：资产 id（可空） */
    private Long assetId;
    /** 绑定解析用：资产类型编码（可空） */
    private String assetTypeCode;
    /** 绑定解析用：频率编码（可空） */
    private String frequencyCode;

    /** 干跑：跑阶段但不 persist / 不 dispatch */
    private Boolean dryRun;
    /** 跑完该阶段后停止（含该阶段），阶段名枚举字符串 */
    private String stopAfterPhase;

    /** 重排：源运行作业 id（replan 必填，复用作 runtimeJobId） */
    private String sourceRuntimeJobId;
    /** 重排：剩余停靠点 id（优先）；与 completedSlotIds 二选一，均缺则失败 */
    private List<String> remainingStopIds;
    /** 重排：已完成计划点 id，用于反推剩余停靠点 */
    private List<String> completedSlotIds;
}
