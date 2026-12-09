package cn.cheers.x.module.dynamicbusiness.service.alarm;

/**
 * 告警相关平台型号编码。
 *
 * <p>负责：按编码取型号，不按中文名称查。</p>
 * <p>不负责：创建型号、运行时补建。</p>
 */
public final class AlarmModelCodes {

    public static final String ALARM_RECORD = "alarm_record";
    public static final String RULE_HIGH = "alarm_rule_high";
    public static final String RULE_LOW = "alarm_rule_low";
    public static final String RULE_SWITCH = "alarm_rule_switch";
    public static final String RULE_RATE = "alarm_rule_rate";
    public static final String RULE_PATTERN = "alarm_rule_pattern";
    public static final String RULE_COMBINED = "alarm_rule_combined";
    public static final String STRATEGY_GENERIC = "strategy_generic";
    public static final String LINKAGE_ALARM_RULE = "linkage_alarm_rule";

    private AlarmModelCodes() {
    }
}
