package cn.cheers.x.alarm.service.alarm;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.api.alarm.AlarmCatalogWriteRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogOpenReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogOperateReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogRemindItemDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogRemindReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.alarm.dto.AlarmCatalogSignalCloseReqDTO;
import cn.cheers.x.framework.common.util.object.BeanUtils;
import cn.cheers.x.alarm.controller.admin.vo.alarm.*;
import cn.cheers.x.alarm.controller.admin.vo.type.AlarmTypeCategoryVO;
import cn.cheers.x.alarm.controller.admin.vo.type.AlarmTypeEntityVO;
import cn.cheers.x.alarm.controller.admin.vo.type.AlarmTypeModelVO;
import cn.cheers.x.alarm.convert.AlarmConvert;
import cn.cheers.x.alarm.dal.dataobject.AlarmAttachmentDO;
import cn.cheers.x.alarm.dal.dataobject.AlarmDO;
import cn.cheers.x.alarm.dal.mysql.AlarmAttachmentMapper;
import cn.cheers.x.alarm.enums.AlarmCloseReasonEnum;
import cn.cheers.x.alarm.enums.AlarmHandleResultEnum;
import cn.cheers.x.alarm.enums.AlarmLevelEnum;
import cn.cheers.x.alarm.enums.AlarmSourceEnum;
import cn.cheers.x.alarm.enums.AlarmStatusEnum;
import cn.cheers.x.alarm.service.audit.AlarmAuditService;
import cn.cheers.x.alarm.service.notify.NotificationService;
import cn.cheers.x.alarm.service.type.AlarmTypeService;
import cn.cheers.x.system.api.user.AdminUserApi;
import cn.cheers.x.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

import static cn.cheers.x.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;
import static cn.cheers.x.alarm.enums.ErrorCodeConstants.*;

/**
 * 告警核心服务实现类
 *
 * @author 告警管理模块
 */
@Service
@Validated
@Slf4j
public class AlarmServiceImpl implements AlarmService {

    /**
     * 告警编码前缀
     */
    private static final String ALARM_CODE_PREFIX = "ALM";

    /**
     * 告警编码序号 Redis Key 前缀
     */
    private static final String ALARM_CODE_SEQ_KEY_PREFIX = "alarm:code:seq:";

    @Resource
    private AlarmAttachmentMapper alarmAttachmentMapper;

    @Resource
    private AlarmTypeService alarmTypeService;

    @Resource
    private AlarmAuditService alarmAuditService;

    @Resource
    private AdminUserApi adminUserApi;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private NotificationService notificationService;

    @Resource
    private cn.cheers.x.alarm.service.websocket.AlarmWebSocketService alarmWebSocketService;

    @Resource
    private AlarmCatalogWriteRpcApi alarmCatalogWriteRpcApi;

    @Resource
    private AlarmCatalogReader alarmCatalogReader;

    // ========== 告警触发相关 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AlarmRespVO triggerAlarm(AlarmTriggerReqVO triggerReqVO) {
        // 告警类型是否属于告警目录，由目录写入判断。这里不再查旧告警类型表。
        validateAlarmLevel(triggerReqVO.getAlarmLevel());

        // 五分钟内同一设备、同一分类是否并到还开着的记录，由目录写入决定。这里不另记一份。
        String alarmCode = generateAlarmCode();
        Long catalogId = openCatalog(
                triggerReqVO.getAlarmTypeId(),
                alarmCode,
                triggerReqVO.getAlarmContent(),
                triggerReqVO.getAlarmLevel(),
                triggerReqVO.getAlarmContent(),
                triggerReqVO.getDeviceId(),
                triggerReqVO.getLocationId(),
                triggerReqVO.getTriggerValue(),
                triggerReqVO.getThresholdValue(),
                triggerReqVO.getRuleId());
        log.info("[triggerAlarm][告警已写入告警目录] alarmId={}, alarmCode={}, deviceId={}, alarmTypeId={}",
                catalogId, alarmCode, triggerReqVO.getDeviceId(), triggerReqVO.getAlarmTypeId());
        return catalogOpened(catalogId, alarmCode, triggerReqVO.getAlarmTypeId(), triggerReqVO.getAlarmLevel(),
                triggerReqVO.getAlarmContent(), triggerReqVO.getDeviceId(), AlarmSourceEnum.SYSTEM.getSource());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean eliminateBySignal(Long deviceId, Long ruleId) {
        if (deviceId == null || ruleId == null) {
            throw new ServiceException(400, "消除告警要带设备和规则");
        }
        return closeCatalogBySignal(deviceId, ruleId);
    }

    @Override
    public AlarmDO checkSuppression(Long deviceId, Long alarmTypeId) {
        // 五分钟合并发生在目录写入。这里不查、不返回另一份告警。
        return null;
    }

    @Override
    public void incrementTriggerCount(Long alarmId) {
        // 再次出现写在目录记录的脉络里。这里不改另一份次数。
    }

    @Override
    public String generateAlarmCode() {
        // 格式：ALM-YYYYMMDD-XXXXX
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String seqKey = ALARM_CODE_SEQ_KEY_PREFIX + dateStr;
        
        // 使用 Redis 自增获取序号
        Long seq = stringRedisTemplate.opsForValue().increment(seqKey);
        if (seq != null && seq == 1L) {
            // 第一次创建，设置过期时间为2天（确保跨天后仍能正常工作）
            stringRedisTemplate.expire(seqKey, 2, TimeUnit.DAYS);
        }
        
        // 格式化序号为5位数字
        String seqStr = String.format("%05d", seq != null ? seq : 1);
        return ALARM_CODE_PREFIX + "-" + dateStr + "-" + seqStr;
    }

    // ========== 校验方法 ==========

    /**
     * 校验告警类型是否存在
     */
    private void validateAlarmTypeExists(Long alarmTypeId) {
        if (alarmTypeId == null) {
            throw exception(ALARM_TYPE_NOT_EXISTS);
        }
        if (!alarmTypeService.existsAlarmType(alarmTypeId)) {
            throw exception(ALARM_TYPE_NOT_EXISTS);
        }
    }

    /**
     * 校验告警级别是否有效
     */
    private void validateAlarmLevel(String alarmLevel) {
        if (StrUtil.isBlank(alarmLevel)) {
            throw exception(ALARM_LEVEL_INVALID);
        }
        AlarmLevelEnum levelEnum = AlarmLevelEnum.getByLevel(alarmLevel);
        if (levelEnum == null) {
            throw exception(ALARM_LEVEL_INVALID);
        }
    }

    // ========== 子任务 7.3：人工上报 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AlarmRespVO reportAlarm(AlarmReportReqVO reportReqVO) {
        validateAlarmLevel(reportReqVO.getAlarmLevel());
        
        // 3. 校验附件（BR-VAL-004：最多5个，单个不超过10MB）
        validateAttachments(reportReqVO.getAttachments());

        String alarmCode = generateAlarmCode();
        Long catalogId = openCatalog(
                reportReqVO.getAlarmTypeId(),
                alarmCode,
                reportReqVO.getAlarmContent(),
                reportReqVO.getAlarmLevel(),
                reportReqVO.getAlarmContent(),
                reportReqVO.getDeviceId(),
                reportReqVO.getLocationId(),
                null,
                null,
                null);
        saveAttachments(catalogId, reportReqVO.getAttachments());
        log.info("[reportAlarm][人工上报已写入告警目录] alarmId={}, alarmCode={}, reportUserId={}",
                catalogId, alarmCode, getLoginUserId());
        return catalogOpened(catalogId, alarmCode, reportReqVO.getAlarmTypeId(), reportReqVO.getAlarmLevel(),
                reportReqVO.getAlarmContent(), reportReqVO.getDeviceId(), AlarmSourceEnum.MANUAL.getSource());
    }

    /**
     * 打开告警目录里的一条记录。返回目录记录编号。
     * 告警类型编号对不上告警目录分类时，由目录写入拒绝。
     */
    private Long openCatalog(Long categoryId, String recordCode, String name, String level, String content,
                             Long deviceId, Long locationId, String triggerValue, String thresholdValue,
                             Long ruleId) {
        AlarmCatalogOpenReqDTO req = new AlarmCatalogOpenReqDTO();
        req.setTenantId(TenantContextHolder.getRequiredTenantId());
        req.setCategoryId(categoryId);
        req.setRecordCode(recordCode);
        req.setName(name);
        req.setLevel(level);
        req.setContent(content);
        req.setDeviceId(deviceId);
        req.setLocationId(locationId);
        req.setTriggerValue(triggerValue);
        req.setThresholdValue(thresholdValue);
        req.setRuleId(ruleId);
        return alarmCatalogWriteRpcApi.open(req).getCheckedData();
    }

    /** 目录记录上的确认、处理或关闭。旧表行不走这里。 */
    private void catalogOperate(Long entityId, String operationCode, String note) {
        AlarmCatalogOperateReqDTO req = new AlarmCatalogOperateReqDTO();
        req.setTenantId(TenantContextHolder.getRequiredTenantId());
        req.setEntityId(entityId);
        req.setOperationCode(operationCode);
        req.setNote(note);
        alarmCatalogWriteRpcApi.operate(req).getCheckedData();
    }

    /** 目录里按设备和规则消除。没有记录时是 false，不抛错。 */
    private boolean closeCatalogBySignal(Long deviceId, Long ruleId) {
        AlarmCatalogSignalCloseReqDTO req = new AlarmCatalogSignalCloseReqDTO();
        req.setTenantId(TenantContextHolder.getRequiredTenantId());
        req.setDeviceId(deviceId);
        req.setRuleId(ruleId);
        Boolean closed = alarmCatalogWriteRpcApi.signalClose(req).getCheckedData();
        return Boolean.TRUE.equals(closed);
    }

    private static AlarmRespVO catalogOpened(Long id, String alarmCode, Long typeId, String level, String content,
                                             Long deviceId, String source) {
        AlarmRespVO vo = new AlarmRespVO();
        vo.setId(id);
        vo.setAlarmCode(alarmCode);
        vo.setAlarmTypeId(typeId);
        vo.setAlarmLevel(level);
        vo.setAlarmContent(content);
        vo.setDeviceId(deviceId);
        vo.setAlarmStatus(AlarmStatusEnum.PENDING.getStatus());
        vo.setAlarmSource(source);
        return vo;
    }

    /**
     * 校验附件（BR-VAL-004）
     * 
     * <p>业务规则：
     * <ul>
     *   <li>附件最多5个</li>
     *   <li>单个文件不超过10MB</li>
     *   <li>仅支持 jpg/png/mp4 格式</li>
     * </ul>
     * </p>
     */
    private void validateAttachments(List<AlarmReportReqVO.AttachmentVO> attachments) {
        if (CollUtil.isEmpty(attachments)) {
            return;
        }
        // 校验附件数量不超过5个
        if (attachments.size() > 5) {
            throw exception(ALARM_ATTACHMENT_COUNT_EXCEED);
        }
        // 校验每个附件
        long maxSize = 10 * 1024 * 1024L; // 10MB
        for (AlarmReportReqVO.AttachmentVO attachment : attachments) {
            // 校验附件大小不超过10MB
            if (attachment.getFileSize() != null && attachment.getFileSize() > maxSize) {
                throw exception(ALARM_ATTACHMENT_SIZE_EXCEED);
            }
            // 校验附件类型（仅支持 jpg/png/mp4 格式）
            validateAttachmentType(attachment.getFileName(), attachment.getFileType());
        }
    }

    /**
     * 校验附件类型
     * 
     * <p>仅支持 jpg/png/mp4 格式（BR-VAL-004）</p>
     */
    private void validateAttachmentType(String fileName, String fileType) {
        // 支持的文件扩展名
        String[] allowedExtensions = {"jpg", "jpeg", "png", "mp4"};
        // 支持的文件类型
        String[] allowedFileTypes = {"IMAGE", "VIDEO"};
        
        // 校验文件类型
        if (StrUtil.isNotBlank(fileType)) {
            boolean validFileType = false;
            for (String allowed : allowedFileTypes) {
                if (allowed.equalsIgnoreCase(fileType)) {
                    validFileType = true;
                    break;
                }
            }
            if (!validFileType) {
                throw exception(ALARM_ATTACHMENT_TYPE_INVALID);
            }
        }
        
        // 校验文件扩展名
        if (StrUtil.isNotBlank(fileName)) {
            String extension = getFileExtension(fileName);
            if (StrUtil.isNotBlank(extension)) {
                boolean validExtension = false;
                for (String allowed : allowedExtensions) {
                    if (allowed.equalsIgnoreCase(extension)) {
                        validExtension = true;
                        break;
                    }
                }
                if (!validExtension) {
                    throw exception(ALARM_ATTACHMENT_TYPE_INVALID);
                }
            }
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String fileName) {
        if (StrUtil.isBlank(fileName)) {
            return null;
        }
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < fileName.length() - 1) {
            return fileName.substring(lastDotIndex + 1);
        }
        return null;
    }

    /**
     * 保存附件
     */
    private void saveAttachments(Long alarmId, List<AlarmReportReqVO.AttachmentVO> attachments) {
        if (CollUtil.isEmpty(attachments)) {
            return;
        }
        List<AlarmAttachmentDO> attachmentDOs = AlarmConvert.INSTANCE.convertAttachmentReqList(attachments);
        for (AlarmAttachmentDO attachmentDO : attachmentDOs) {
            attachmentDO.setAlarmId(alarmId);
            alarmAttachmentMapper.insert(attachmentDO);
        }
    }

    // ========== 子任务 7.4：生命周期管理 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void acknowledgeAlarm(Long id, AlarmAcknowledgeReqVO acknowledgeReqVO) {
        // 确认只走告警目录上的「标记处理中」。能不能从当前状态做，由该操作决定。
        String remark = acknowledgeReqVO != null ? acknowledgeReqVO.getAcknowledgeRemark() : null;
        catalogOperate(id, "mark_handling", remark);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleAlarm(Long id, AlarmHandleReqVO handleReqVO) {
        // 处理同样走「标记处理中」。措施和结果写进该操作的说明。状态是否允许，由该操作决定。
        validateHandleResult(handleReqVO.getHandleResult());
        String note = handleReqVO.getHandleMeasure() + " " + handleReqVO.getHandleResult();
        catalogOperate(id, "mark_handling", note);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeAlarm(Long id, AlarmCloseReqVO closeReqVO) {
        // 关闭只走告警目录上的「关闭」。关闭原因仍要先填。状态是否允许，由该操作决定。
        validateCloseReason(closeReqVO.getCloseReason());
        String remark = closeReqVO.getCloseRemark() == null ? "" : closeReqVO.getCloseRemark();
        catalogOperate(id, "close", closeReqVO.getCloseReason() + " " + remark);
    }

    /**
     * 校验处理结果是否有效
     */
    private void validateHandleResult(String handleResult) {
        if (StrUtil.isBlank(handleResult)) {
            throw exception(ALARM_HANDLE_RESULT_INVALID);
        }
        AlarmHandleResultEnum resultEnum = AlarmHandleResultEnum.getByResult(handleResult);
        if (resultEnum == null) {
            throw exception(ALARM_HANDLE_RESULT_INVALID);
        }
    }

    /**
     * 校验关闭原因是否有效
     */
    private void validateCloseReason(String closeReason) {
        if (StrUtil.isBlank(closeReason)) {
            throw exception(ALARM_CLOSE_REASON_REQUIRED);
        }
        AlarmCloseReasonEnum reasonEnum = AlarmCloseReasonEnum.getByReason(closeReason);
        if (reasonEnum == null) {
            throw exception(ALARM_CLOSE_REASON_INVALID);
        }
    }

    /**
     * 获取用户名称
     */
    private String getUserName(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            cn.cheers.x.framework.common.pojo.CommonResult<AdminUserRespDTO> result = adminUserApi.getUser(userId);
            if (result != null && result.isSuccess() && result.getData() != null) {
                return result.getData().getNickname();
            }
        } catch (Exception e) {
            log.warn("[getUserName][获取用户信息失败] userId={}, error={}", userId, e.getMessage());
        }
        return null;
    }

    /**
     * 获取客户端 IP 地址
     */
    private String getClientIpAddress() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                // 优先从 X-Forwarded-For 头获取（代理场景）
                String ip = request.getHeader("X-Forwarded-For");
                if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                    ip = request.getHeader("Proxy-Client-IP");
                }
                if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                    ip = request.getHeader("WL-Proxy-Client-IP");
                }
                if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                    ip = request.getHeader("HTTP_CLIENT_IP");
                }
                if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                    ip = request.getHeader("HTTP_X_FORWARDED_FOR");
                }
                if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                    ip = request.getRemoteAddr();
                }
                // 如果是多个代理，取第一个 IP
                if (ip != null && ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        } catch (Exception e) {
            log.warn("[getClientIpAddress][获取客户端IP失败] error={}", e.getMessage());
        }
        return null;
    }

    /** 按告警目录编号读那条记录，供通知和联动使用。目录里没有就返回 null。 */
    @Override
    public AlarmDO getAlarm(Long id) {
        return alarmCatalogReader.read(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkAndEscalateAlarms() {
        // 超时仍未处理的记录在告警目录。提醒走目录上的超时提醒，级别保持不变。
        log.info("[checkAndEscalateAlarms] 开始检查需要超时提醒的告警");
        int reminded = 0;
        for (AlarmLevelEnum levelEnum : AlarmLevelEnum.values()) {
            AlarmCatalogRemindReqDTO req = new AlarmCatalogRemindReqDTO();
            req.setTenantId(TenantContextHolder.getRequiredTenantId());
            req.setLevel(levelEnum.getLevel());
            req.setOlderThanMinutes(levelEnum.getEscalationTimeoutMinutes());
            List<AlarmCatalogRemindItemDTO> items = alarmCatalogWriteRpcApi.remindOverdue(req).getCheckedData();
            if (items == null) {
                items = Collections.emptyList();
            }
            for (AlarmCatalogRemindItemDTO item : items) {
                notifyOverdue(item);
                reminded++;
            }
        }
        log.info("[checkAndEscalateAlarms] 超时提醒完成，共 {} 条", reminded);
    }

    /** 通知用的临时对象不落库。目录记录才是人要看的告警。 */
    private void notifyOverdue(AlarmCatalogRemindItemDTO item) {
        AlarmDO notice = new AlarmDO();
        notice.setId(item.getId());
        notice.setAlarmCode(item.getCode());
        notice.setAlarmLevel(item.getLevel());
        notice.setAlarmContent(item.getContent());
        notice.setAlarmTypePath(item.getName());
        notice.setDeviceName(item.getDevice());
        notice.setLocationName(item.getLocation());
        notice.setCreateTime(item.getCreateTime());
        notice.setEscalationTime(LocalDateTime.now());
        notice.setEscalationLevel(1);
        try {
            notificationService.sendEscalationNotification(notice);
        } catch (RuntimeException ex) {
            log.error("[checkAndEscalateAlarms] 超时提醒通知失败: alarmId={}", item.getId(), ex);
        }
        alarmWebSocketService.pushAlarmEscalation(notice);
    }

    // ========== 批量操作相关 ==========

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchAcknowledgeAlarms(List<Long> ids, AlarmAcknowledgeReqVO acknowledgeReqVO) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        for (Long id : ids) {
            try {
                acknowledgeAlarm(id, acknowledgeReqVO);
            } catch (Exception e) {
                log.warn("[batchAcknowledgeAlarms][批量确认告警失败] alarmId={}, error={}", id, e.getMessage());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchCloseAlarms(List<Long> ids, AlarmCloseReqVO closeReqVO) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        for (Long id : ids) {
            try {
                closeAlarm(id, closeReqVO);
            } catch (Exception e) {
                log.warn("[batchCloseAlarms][批量关闭告警失败] alarmId={}, error={}", id, e.getMessage());
            }
        }
    }

}
