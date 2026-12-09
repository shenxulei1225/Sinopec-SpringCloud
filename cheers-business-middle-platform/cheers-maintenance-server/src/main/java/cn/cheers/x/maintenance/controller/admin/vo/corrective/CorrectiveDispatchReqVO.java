package cn.cheers.x.maintenance.controller.admin.vo.corrective;
import lombok.Data;
@Data
public class CorrectiveDispatchReqVO {
    /** 可选；缺省走绑定解析（需 assetTypeCode） */
    private Long fieldStandardId;
    /** 派单班组。必填，写入工单目录。 */
    private Long assigneeTeamId;
    /** 所属场站。必填，工单目录按场站列出。 */
    private Long facilityId;
}
