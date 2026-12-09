package cn.cheers.x.emergency.command.service;

/**
 * 应急指挥这条链写在数据目录上的字段。
 *
 * 管什么：事件和预案各自保存哪些业务值。执行记录写在事件上。
 * 不管什么：步骤树怎么编辑。步骤仍用平台步骤管理。
 * 禁止：把这些值写进旧应急服务的事件表或预案表。
 */
public final class EmergencyCommandFields {

    public static final String EVENT_CATALOG = "emergency";
    public static final String PLAN_CATALOG = "emergentcy_plan";

    /** 管线事件填这一条管线。所属单位读这条管线自己的所属组织。 */
    public static final String PIPELINE_SEGMENT = "pipeline_segment_id";
    /** 场站事件填这座站。所属单位读这座站自己的所属组织，不读它连接的管线。 */
    public static final String FACILITY = "facility_id";
    /** 事件中心点。列周边资源的圆心，存在事件的专用列上。 */
    public static final String LONGITUDE = "longitude";
    public static final String LATITUDE = "latitude";
    public static final String LOCATION_TEXT = "location_text";

    /** 应急资源目录。资源位置在 coordinate_gis 里，资源分类挂在本目录的分类树上。 */
    public static final String RESOURCE_CATALOG = "emergency_resource";
    /** 设备管理。能点名到一台的物资仍是这一条设备，不另建物资目录。 */
    public static final String EQUIPMENT_CATALOG = "equipment";
    /** 这台设备标明用于救援。写在设备自己的记录上。 */
    public static final String RESCUE_MATERIAL = "rescue_material";
    /** 这台设备已经为某起事件出库。有值时不再出现在可调拨存量里。 */
    public static final String RESCUE_OUTBOUND_EVENT = "rescue_outbound_event_id";
    /** 这一次调拨清单。写在事件上。确认前不改设备，也不改可用数量。 */
    public static final String DISPATCH_PLAN = "dispatch_plan";
    /** 应急队伍。周边名单可切换到这本目录，位置仍按事件中心算距离。 */
    public static final String TEAM_CATALOG = "emergency_team";
    /** 外部救援资源。周边名单可切换到这本目录。 */
    public static final String EXTERNAL_CATALOG = "external_rescue_resource";
    /** 用户目录。指挥组席位上选的人存这本目录的人员编号。 */
    public static final String USER_CATALOG = "user_account";
    /** 紧急通讯录。信息报送图上的收件对象存这本目录的编号。 */
    public static final String CONTACT_CATALOG = "emergency_contact";
    /** 应急专家库。现场工作组里担任专家的人存这本目录的编号，不存用户目录编号。 */
    public static final String EXPERT_CATALOG = "emergency_expert";
    public static final String RESOURCE_COORDINATE = "coordinate_gis";
    public static final String RESOURCE_AVAILABLE = "available_quantity";
    public static final String RESOURCE_TOTAL = "total_quantity";

    public static final String ALERT_ID = "alert_id";
    /** 事件发生时间。模型字段码，落在事件的发生时间列。人工接报填写。 */
    public static final String OCCURRED_AT = "occurred_at";
    /** 接报时上传的照片地址。只存上传后的地址，不存文件本身。 */
    public static final String INTAKE_PHOTOS = "intake_photos";
    /** 接报时写下的事故经过。照片在 intake_photos。这是这一起事件的事故情景。 */
    public static final String INTAKE_NOTE = "intake_note";
    /** 预案上的指挥班子。启动时抄到事件的 command_org，之后不再跟预案改。 */
    public static final String COMMAND_ORG_TEMPLATE = "command_org_template";
    /** 这份预案的应急流程图。事件按这张图走，不在代码里写死某一份预案的判断。 */
    public static final String RESPONSE_FLOW = "response_flow_graph";
    /** 这起事件在流程图上停住的框。阶段仍只看 event_status。 */
    public static final String FLOW_NODE_ID = "flow_node_id";
    /** 这一起事件启动时写下的指挥机构和当时的人。 */
    public static final String COMMAND_ORG = "command_org";
    /** 这起事件召开的应急会议。含会议号、参会人和是否已发通知。一场事件只建一次。 */
    public static final String EMERGENCY_MEETING = "emergency_meeting";
    /** 这份预案要求具备的资源：每行资源类型（站内应急资源的分类编号）、数量、单位。不分场站。 */
    public static final String RESOURCE_REQUIREMENTS = "resource_requirements";
    /** 资源放在场站还是作业区仓库。仓库必须自带坐标，不用场站坐标顶上。 */
    public static final String STORAGE_PLACE = "storage_place";
    public static final String STORAGE_WAREHOUSE = "warehouse";
    public static final String EVENT_STATUS = "event_status";
    public static final String JUDGED_REAL = "judged_real";
    public static final String EVENT_TYPE = "event_type";
    public static final String RESPONSE_LEVEL = "response_level";
    /**
     * 不分等级的预案，整份响应步骤放在这一档。
     * 键和名称都是指挥阶段「应急响应」，不是 I级、II级这种响应等级。
     */
    public static final String UNGRADED_RESPONSE = "response";
    public static final String UNGRADED_RESPONSE_LABEL = "应急响应";
    public static final String JUDGE_COMMENT = "judge_comment";
    /** 提交研判的时间。启动时间记在事件脉络里。 */
    public static final String ASSESS_TIME = "assess_time";
    /** 用户点「触发应急事件」的时间。没有这次点击时为空。 */
    public static final String TRIGGER_TIME = "trigger_time";

    public static final String PLAN_STATUS = "plan_status";
    public static final String PLAN_EFFECTIVE = "生效";
    /** 版本发布状态。研判和启动只接受已发布。 */
    public static final String PLAN_PUBLISH_STATUS = "publish_status";
    public static final String PLAN_PUBLISHED = "PUBLISHED";

    public static final String EVENT_ID = "event_id";
    public static final String PLAN_ID = "plan_id";
    public static final String STEP_TREE = "step_tree_json";
    /** 预警阶段的步骤。不分级别，和响应步骤分开存。 */
    public static final String WARNING_STEPS = "warning_step_tree_json";
    /** 后期处置阶段的步骤。不分级别，和预警、响应步骤分开存。 */
    public static final String AFTERMATH_STEPS = "aftermath_step_tree_json";
    /** 现场处置步骤。不分级别，不写进每一级响应。 */
    public static final String ONSITE_STEPS = "onsite_step_tree_json";
    /** 这起事件上已经发生的启动、变级、完成和上报。只追加。 */
    public static final String EVENT_TIMELINE = "event_timeline";
    /** 当前用的预案和级别。级别变化只改这里，不改脉络里的旧记录。 */
    public static final String CURRENT_PLAN_STATE = "current_plan_state";
    public static final String LEVEL_WARNING = "warning";
    /** 后期处置步骤在指挥页上的级别键。不是响应等级。 */
    public static final String LEVEL_AFTERMATH = "aftermath";
    /** 现场处置步骤在指挥页上的级别键。不是响应等级，也不改变事件阶段。 */
    public static final String LEVEL_ONSITE = "onsite";
    public static final String RESPONSE_STATUS = "response_status";
    public static final String RESPONSE_RUNNING = "进行中";

    public static final String STATUS_PENDING = "待研判";
    /** 预警阶段。预案上的预警步骤在这个阶段执行。 */
    public static final String STATUS_WARNING = "预警";
    public static final String STATUS_RESPONDING = "响应中";
    /** 应急响应之后的阶段。图层状态显示「后期处置」，不再显示等级。 */
    public static final String STATUS_AFTERMATH = "后期处置";
    /** 关闭。不成立和办完都进这个阶段。结案后仍可再选阶段改回去。 */
    public static final String STATUS_CLOSED = "结案";
    /**
     * 历史结案栏。新的关闭改事件阶段为结案，不再用这一栏判断关没关。
     */
    public static final String CASE_STATUS = "case_status";
    public static final String CASE_OPEN = "处置中";
    public static final String CASE_CLOSED = "已结案";
    /** 预案上的启动规则。指挥只读。 */
    public static final String START_RULES = "start_rules";
    /** 预案上的信息上报安排。每一行写打开哪一张表。指挥填表仍读这一份。 */
    public static final String INFORMATION_REPORTS = "information_reports";
    /**
     * 预案上的信息报送图。框是单位，线上每一条上报写对象和时限。
     * 有这张图时，超时只读这里。没有这张图时，仍读步骤和应急流程里写明的时长。
     */
    public static final String INFORMATION_REPORT_FLOW = "information_report_flow";

    public static final String STEP_RUN_STATUS = "runStatus";
    public static final String STEP_COMPLETED_AT = "completedAt";
    public static final String STEP_OPEN = "未完成";
    public static final String STEP_RUNNING = "执行中";
    public static final String STEP_DONE = "已完成";
    public static final String STEP_STARTED_AT = "startedAt";
    public static final String STEP_STAGE_KEY = "stageKey";

    public static final String STAGE_REPORT = "report";
    public static final String STAGE_ASSESS = "assess";
    public static final String STAGE_WARNING = "warning";
    public static final String STAGE_RESPONSE = "response";

    private EmergencyCommandFields() {
    }
}
