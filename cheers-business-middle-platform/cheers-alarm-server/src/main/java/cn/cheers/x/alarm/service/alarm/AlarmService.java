package cn.cheers.x.alarm.service.alarm;

import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.alarm.controller.admin.vo.alarm.*;
import cn.cheers.x.alarm.dal.dataobject.AlarmDO;
import jakarta.validation.Valid;

import java.util.List;

/**
 * 告警核心服务接口
 * 
 * <p>负责告警的创建、查询、状态管理和生命周期控制。</p>
 * 
 * <p>告警生命周期状态流转：
 * <pre>
 * PENDING（待确认）→ ACKNOWLEDGED（已确认）→ HANDLING（处理中）→ CLOSED（已关闭）
 * </pre>
 * </p>
 * 
 * <p>核心功能：
 * <ul>
 *   <li>告警触发：系统自动触发告警（FR-001）</li>
 *   <li>人工上报：值班员手动上报告警（FR-002）</li>
 *   <li>实时告警查询：查询当前活跃的告警（FR-004）</li>
 *   <li>历史告警查询：查询已关闭的告警（FR-005）</li>
 *   <li>告警生命周期管理：确认、处理、关闭（FR-009）</li>
 * </ul>
 * </p>
 * 
 * <p>业务规则：
 * <ul>
 *   <li>BR-BIZ-001：同一设备5分钟内相同类型告警抑制</li>
 *   <li>BR-BIZ-002：告警升级规则（超时未确认时增强提醒）</li>
 *   <li>BR-STA-001：告警状态只能按顺序流转</li>
 *   <li>BR-STA-002：告警关闭前必须填写关闭原因</li>
 *   <li>BR-VAL-003：人工上报告警内容长度10-500字</li>
 * </ul>
 * </p>
 *
 * @author 告警管理模块
 */
public interface AlarmService {

    // ========== 告警触发相关 ==========

    /**
     * 系统自动触发告警
     * 
     * <p>当设备监测数据超过预设阈值时，系统自动触发告警。
     * 触发前会进行告警抑制检查（BR-BIZ-001：5分钟内相同告警抑制）。</p>
     *
     * @param triggerReqVO 告警触发请求
     * @return 告警信息，如果被抑制则返回原告警信息
     */
    AlarmRespVO triggerAlarm(@Valid AlarmTriggerReqVO triggerReqVO);

    /**
     * 报警标识灭掉后，把这台设备上这条规则还亮着的告警改成已消除。
     * 记录留着。没有还亮着的告警时不新建。人点的关闭不走这里。
     *
     * @return 改到了一条则 true
     */
    boolean eliminateBySignal(Long deviceId, Long ruleId);

    /**
     * 人工上报告警
     * 
     * <p>值班员手动上报告警，支持上传附件（最多5个，单个不超过10MB）。
     * 告警内容长度必须在10-500字之间（BR-VAL-003）。</p>
     *
     * @param reportReqVO 人工上报请求
     * @return 告警信息
     */
    AlarmRespVO reportAlarm(@Valid AlarmReportReqVO reportReqVO);

    // ========== 告警生命周期管理 ==========

    /**
     * 确认告警
     * 
     * <p>将告警状态从 PENDING 更新为 ACKNOWLEDGED。
     * 只有待确认状态的告警可以确认（BR-STA-001）。</p>
     *
     * @param id              告警ID
     * @param acknowledgeReqVO 确认请求
     */
    void acknowledgeAlarm(Long id, @Valid AlarmAcknowledgeReqVO acknowledgeReqVO);

    /**
     * 处理告警
     * 
     * <p>将告警状态从 ACKNOWLEDGED 更新为 HANDLING。
     * 只有已确认状态的告警可以处理（BR-STA-001）。
     * 处理时必须填写处理措施和处理结果。</p>
     *
     * @param id          告警ID
     * @param handleReqVO 处理请求
     */
    void handleAlarm(Long id, @Valid AlarmHandleReqVO handleReqVO);

    /**
     * 关闭告警
     * 
     * <p>将告警状态从 HANDLING 更新为 CLOSED。
     * 只有处理中状态的告警可以关闭（BR-STA-001）。
     * 关闭时必须填写关闭原因（BR-STA-002）。</p>
     *
     * @param id         告警ID
     * @param closeReqVO 关闭请求
     */
    void closeAlarm(Long id, @Valid AlarmCloseReqVO closeReqVO);

    /**
     * 按告警目录编号读那条记录，拼成通知和联动要用的告警信息。
     * 拼出来的对象不落库。目录里没有这条时返回 null。
     */
    AlarmDO getAlarm(Long id);

    // ========== 告警抑制相关 ==========

    /**
     * 五分钟合并不在这里做。
     * 同一设备、同一分类在五分钟内再次出现时，由告警目录写入并到还开着的那条记录。
     * 这个方法固定返回 null，避免再留一份抑制结果。
     */
    AlarmDO checkSuppression(Long deviceId, Long alarmTypeId);

    /**
     * 再次出现的次数写在目录记录的脉络里。这个方法不再改另一份次数。
     */
    void incrementTriggerCount(Long alarmId);

    // ========== 告警升级相关 ==========

    /**
     * 检查并升级超时未确认的告警
     * 
     * <p>告警未在规定时间内确认时，系统保持原有告警级别不变，
     * 但通过更强烈的界面闪烁和加大告警音量来提醒值班员（BR-BIZ-002）。</p>
     * 
     * <p>升级超时时间：
     * <ul>
     *   <li>信息级别：30分钟</li>
     *   <li>警告级别：15分钟</li>
     *   <li>严重级别：5分钟</li>
     *   <li>紧急级别：1分钟</li>
     * </ul>
     * </p>
     */
    void checkAndEscalateAlarms();

    // ========== 告警编码生成 ==========

    /**
     * 生成告警编码
     * 
     * <p>格式：ALM-YYYYMMDD-XXXXX，其中 XXXXX 为当天的序号。</p>
     *
     * @return 告警编码
     */
    String generateAlarmCode();

    // ========== 批量操作相关 ==========

    /**
     * 批量确认告警
     * 
     * <p>批量将多个告警状态从 PENDING 更新为 ACKNOWLEDGED。</p>
     *
     * @param ids              告警ID列表
     * @param acknowledgeReqVO 确认请求
     */
    void batchAcknowledgeAlarms(List<Long> ids, @Valid AlarmAcknowledgeReqVO acknowledgeReqVO);

    /**
     * 批量关闭告警
     * 
     * <p>批量将多个告警状态更新为 CLOSED。
     * 只有处理中状态的告警可以关闭。</p>
     *
     * @param ids        告警ID列表
     * @param closeReqVO 关闭请求
     */
    void batchCloseAlarms(List<Long> ids, @Valid AlarmCloseReqVO closeReqVO);

}
