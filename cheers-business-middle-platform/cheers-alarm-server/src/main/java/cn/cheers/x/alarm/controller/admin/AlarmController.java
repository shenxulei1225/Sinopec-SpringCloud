package cn.cheers.x.alarm.controller.admin;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.alarm.controller.admin.vo.alarm.*;
import cn.cheers.x.alarm.service.alarm.AlarmService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 告警管理 Controller
 * 
 * <p>管什么：人工上报、系统触发，以及确认、处理、关闭。都写进动态数据管理的告警目录。</p>
 * <p>不管什么：告警列表、详情和统计。实时监控告警图层读的是动态数据管理的告警目录接口。</p>
 * <p>禁止：在这里再开一份告警查询或统计，读告警服务自己的旧告警表。</p>
 *
 * @author 告警管理模块
 */
@Tag(name = "管理后台 - 告警管理")
@RestController
@RequestMapping("/alarm/alarms")
@Validated
public class AlarmController {

    @Resource
    private AlarmService alarmService;



    // ========== 人工上报相关 ==========

    @PostMapping("/report")
    @Operation(summary = "人工上报告警", description = "值班员手动上报告警，支持上传附件")
    @PreAuthorize("@ss.hasPermission('alarm:alarm:report')")
    public CommonResult<AlarmRespVO> reportAlarm(@Valid @RequestBody AlarmReportReqVO reportReqVO) {
        AlarmRespVO alarm = alarmService.reportAlarm(reportReqVO);
        return success(alarm);
    }

    // ========== 系统触发告警相关 ==========

    @PostMapping("/trigger")
    @Operation(summary = "系统触发告警", description = "系统自动触发告警，用于设备监测数据超标时自动创建告警")
    @PreAuthorize("@ss.hasPermission('alarm:alarm:trigger')")
    public CommonResult<AlarmRespVO> triggerAlarm(@Valid @RequestBody AlarmTriggerReqVO triggerReqVO) {
        AlarmRespVO alarm = alarmService.triggerAlarm(triggerReqVO);
        return success(alarm);
    }

    // ========== 告警生命周期管理 ==========

    @PostMapping("/{id}/acknowledge")
    @Operation(summary = "确认告警", description = "将告警状态从待确认更新为已确认")
    @Parameter(name = "id", description = "告警ID", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('alarm:alarm:acknowledge')")
    public CommonResult<Boolean> acknowledgeAlarm(@PathVariable("id") Long id,
                                                   @Valid @RequestBody AlarmAcknowledgeReqVO acknowledgeReqVO) {
        alarmService.acknowledgeAlarm(id, acknowledgeReqVO);
        return success(true);
    }

    @PostMapping("/{id}/handle")
    @Operation(summary = "处理告警", description = "将告警状态从已确认更新为处理中")
    @Parameter(name = "id", description = "告警ID", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('alarm:alarm:handle')")
    public CommonResult<Boolean> handleAlarm(@PathVariable("id") Long id,
                                              @Valid @RequestBody AlarmHandleReqVO handleReqVO) {
        alarmService.handleAlarm(id, handleReqVO);
        return success(true);
    }

    @PostMapping("/{id}/close")
    @Operation(summary = "关闭告警", description = "将告警状态从处理中更新为已关闭")
    @Parameter(name = "id", description = "告警ID", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('alarm:alarm:close')")
    public CommonResult<Boolean> closeAlarm(@PathVariable("id") Long id,
                                             @Valid @RequestBody AlarmCloseReqVO closeReqVO) {
        alarmService.closeAlarm(id, closeReqVO);
        return success(true);
    }

    // ========== 批量操作相关 ==========

    @PostMapping("/batch-acknowledge")
    @Operation(summary = "批量确认告警")
    @Parameters({
            @Parameter(name = "ids", description = "告警ID列表", required = true, example = "[1, 2, 3]")
    })
    @PreAuthorize("@ss.hasPermission('alarm:alarm:acknowledge')")
    public CommonResult<Boolean> batchAcknowledgeAlarms(@RequestParam("ids") List<Long> ids,
                                                         @Valid @RequestBody AlarmAcknowledgeReqVO acknowledgeReqVO) {
        alarmService.batchAcknowledgeAlarms(ids, acknowledgeReqVO);
        return success(true);
    }

    @PostMapping("/batch-close")
    @Operation(summary = "批量关闭告警")
    @Parameters({
            @Parameter(name = "ids", description = "告警ID列表", required = true, example = "[1, 2, 3]")
    })
    @PreAuthorize("@ss.hasPermission('alarm:alarm:close')")
    public CommonResult<Boolean> batchCloseAlarms(@RequestParam("ids") List<Long> ids,
                                                   @Valid @RequestBody AlarmCloseReqVO closeReqVO) {
        alarmService.batchCloseAlarms(ids, closeReqVO);
        return success(true);
    }

}
