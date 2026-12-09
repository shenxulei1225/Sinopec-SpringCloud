package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandAssessReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandChangeLevelReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandCloseReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandCompleteStepReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandSetStepStatusReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandDetailRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandEventRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandFromAlertReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandIntakeReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandJudgementReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandLocateReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandPlanRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandRenameReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandReviseIntakeReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyOwnershipFieldRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandStartReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandSubmitReportReqVO;

import java.util.List;

/**
 * 应急指挥写入。
 *
 * 管什么：研判时把选定预案写到事件上，启动后按这份预案读步骤，完成、上报、变级、改名称和结案都写在这一条事件上。
 * 不管什么：预案正文怎么编排。预案在应急预案目录里写好，这里只读取。
 * 禁止：按事件分类另找一份预案。把步骤复制到响应上。变级时清掉原级别的完成和上报。
 */
public interface EmergencyCommandService {

    PageResult<EmergencyCommandEventRespVO> pageEvents(String eventStatus, String eventType, Integer pageNo, Integer pageSize);

    EmergencyCommandEventRespVO getEvent(String eventId);

    /**
     * 接报弹窗要出现的归属项。读当前租户对应急事件目录的归属声明。
     * 没有声明就返回空列表，页面不出现场站或管线。
     */
    List<EmergencyOwnershipFieldRespVO> listOwnershipFields();

    /**
     * 接报选中的管线段或场站，读出所属单位。
     * 所属单位是所属组织往上、机构层级里设成所属单位的那一家。不写入事件。
     */
    cn.cheers.x.emergency.command.controller.admin.vo.EmergencyOwningUnitRespVO owningUnit(
            Long pipelineSegmentId, Long facilityId);

    /** 人工接报。不写告警编号。归属只写这份声明里有的字段。事件进入待研判。 */
    String intake(EmergencyCommandIntakeReqVO reqVO);

    /** 同一告警已转入时拒绝，并说明已经转入。中心点留空，等人补位置。 */
    String openFromAlert(EmergencyCommandFromAlertReqVO reqVO);

    /** 补上或改正事件中心点。已结案的事件拒绝。 */
    void locate(EmergencyCommandLocateReqVO reqVO);

    /** 待研判时改正事故经过和照片。研判之后拒绝。不改名称、位置和发生时间。 */
    void reviseIntake(EmergencyCommandReviseIntakeReqVO reqVO);

    /** 只改这一条事件的名称。已结案的事件拒绝。不改预案，不改脉络。 */
    void rename(EmergencyCommandRenameReqVO reqVO);

    void assess(EmergencyCommandAssessReqVO reqVO);

    /** 图层上确认研判。下拉本身不写。响应中的级别变化才进入脉络。 */
    void confirmJudgement(EmergencyCommandJudgementReqVO reqVO);

    String start(EmergencyCommandStartReqVO reqVO);

    List<EmergencyCommandPlanRespVO> listPlans();

    EmergencyCommandDetailRespVO detail(String eventId);

    void changeLevel(EmergencyCommandChangeLevelReqVO reqVO);

    void completeStep(EmergencyCommandCompleteStepReqVO reqVO);

    void startStep(EmergencyCommandCompleteStepReqVO reqVO);

    /** 改选这一步的状态。误点之后可以改回。以最后一次选择为准。 */
    void setStepStatus(EmergencyCommandSetStepStatusReqVO reqVO);

    void submitReport(EmergencyCommandSubmitReportReqVO reqVO);

    /** 后期处置之后结案。结案状态改为已结案，脉络追加一条结案。已结案不再改。 */
    void closeCase(EmergencyCommandCloseReqVO reqVO);
}
