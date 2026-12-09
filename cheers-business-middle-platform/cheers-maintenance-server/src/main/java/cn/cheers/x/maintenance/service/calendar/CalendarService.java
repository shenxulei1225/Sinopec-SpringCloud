package cn.cheers.x.maintenance.service.calendar;

import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.maintenance.controller.admin.vo.calendar.*;

public interface CalendarService {
    int expand(CalendarExpandReqVO reqVO);
    PageResult<CalendarEntryRespVO> page(CalendarPageReqVO reqVO);
    /**
     * 触发一条日历并派工。
     * 必须带班组和场站。缺了就失败，不调用排程，也不把这条日历标成已触发。
     */
    void trigger(Long entryId, CalendarTriggerReqVO req);
}
