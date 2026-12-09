package cn.cheers.x.module.dynamicbusiness.service.workorder;

/**
 * 工单目录的平台字段与型号编码。
 *
 * <p>负责：让运行时和业务操作配置按全称式编码读写工单字段。</p>
 * <p>不负责：创建字段、按中文名称找编码。</p>
 */
public final class WorkOrderFieldCodes {

    public static final String DIRECTORY = "work_order";

    public static final String MODEL_PATROL = "work_order_patrol";
    public static final String MODEL_UPKEEP = "work_order_upkeep";
    public static final String MODEL_REPAIR = "work_order_repair";
    public static final String MODEL_REVIEW = "work_order_review";

    public static final String STATUS = "work_order_status";
    public static final String ASSIGNEE = "work_order_assignee";
    public static final String TEAM = "work_order_team";
    public static final String CONTENT = "work_order_content";
    public static final String HANDLE_TIME = "work_order_handle_time";
    public static final String PLAN_START = "work_order_plan_start";
    public static final String PLAN_END = "work_order_plan_end";
    public static final String ACTUAL_START = "work_order_actual_start";
    public static final String ACTUAL_FINISH = "work_order_actual_finish";
    public static final String REPAIR_REQUEST = "work_order_repair_request";
    public static final String EQUIPMENT = "work_order_equipment";
    public static final String FAULT_PHENOMENON = "work_order_fault_phenomenon";
    public static final String CAUSE = "work_order_cause";
    public static final String REMEDY = "work_order_remedy";
    public static final String LABOR_HOURS = "work_order_labor_hours";
    public static final String SPARE_PARTS = "work_order_spare_parts";
    public static final String SOURCE_ALARM = "work_order_source_alarm";
    public static final String REVIEW_RESULT = "work_order_review_result";
    /** 执行页步骤列表和已勾选步骤。JSON 文本。 */
    public static final String STEP_CHECKS = "work_order_step_checks";

    private WorkOrderFieldCodes() {
    }
}
