package cn.cheers.x.module.dynamicbusiness.service.alarm;

/**
 * 告警规则目录的平台字段编码。
 *
 * <p>负责：让运行时按全称式编码读取告警规则字段。</p>
 * <p>不负责：创建字段、按中文名称找编码。</p>
 */
public final class AlarmRuleFieldCodes {

    public static final String DIRECTORY = "alarm_rule";

    /** 告警类型。与告警记录共用平台编码 alarm_type。 */
    public static final String ALARM_TYPE = "alarm_type";
    /** 告警级别。与告警记录共用平台编码 alarm_level。 */
    public static final String ALARM_LEVEL = "alarm_level";
    public static final String DEVICE_MODEL = "alarm_rule_device_model";
    public static final String POINT_CODE = "alarm_rule_point_code";
    public static final String HIGH_LIMIT = "alarm_rule_high_limit";
    public static final String HIGH_RECOVER = "alarm_rule_high_recover";
    public static final String LOW_LIMIT = "alarm_rule_low_limit";
    public static final String LOW_RECOVER = "alarm_rule_low_recover";
    public static final String COMPARE_OP = "alarm_rule_compare_op";
    public static final String COMPARE_VALUE = "alarm_rule_compare_value";
    public static final String RATE_LIMIT = "alarm_rule_rate_limit";
    public static final String TIME_WINDOW = "alarm_rule_time_window";
    public static final String PATTERN_TEXT = "alarm_rule_pattern_text";
    public static final String LOGIC = "alarm_rule_logic";
    public static final String CHILDREN = "alarm_rule_children";
    public static final String RAISED_EVENT_TOPIC = "alarm_raised_event_topic_ref";
    public static final String CLEARED_EVENT_TOPIC = "alarm_cleared_event_topic_ref";

    private AlarmRuleFieldCodes() {
    }
}
