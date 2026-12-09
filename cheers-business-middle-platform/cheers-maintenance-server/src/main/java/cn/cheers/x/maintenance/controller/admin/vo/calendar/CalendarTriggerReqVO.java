package cn.cheers.x.maintenance.controller.admin.vo.calendar;

import lombok.Data;

/**
 * 触发一条日历时，调用方带来的派工班组和场站。
 *
 * <p>日历条目上没有这两项。不带就派不出工单，这里不编一个班组或场站。</p>
 */
@Data
public class CalendarTriggerReqVO {

    private Long assigneeTeamId;

    private Long facilityId;
}
