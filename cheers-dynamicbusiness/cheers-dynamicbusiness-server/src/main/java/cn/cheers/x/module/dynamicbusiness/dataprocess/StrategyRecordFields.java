package cn.cheers.x.module.dynamicbusiness.dataprocess;

import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmModelCodes;

/**
 * 通用策略记录上的平台字段编码。
 *
 * <p>负责：判定模块读取已发布策略时使用的列编码。</p>
 * <p>不负责：创建字段、按中文名称找列、运行时补建。</p>
 */
public final class StrategyRecordFields {

    public static final String DIRECTORY = "alarm_strategy";
    public static final String MODEL = AlarmModelCodes.STRATEGY_GENERIC;
    public static final String MODEL_NAME = "通用策略";

    public static final String KIND = "strategy_record_kind";
    public static final String KIND_DOMAIN = "DOMAIN";
    public static final String KIND_STRATEGY = "STRATEGY";
    public static final String KIND_CONDITION = "CONDITION";

    public static final String DOMAIN_ALARM = "alarm";
    public static final String ACTION_SKIP = "不执行";
    public static final String ACTION_RUN = "执行";

    public static final String CONDITION_IDS = "strategy_conditions";
    public static final String MATCH = "strategy_condition_match";
    public static final String ACTION_IDS = "strategy_actions";
    public static final String ACTION_MODE = "strategy_action_mode";
    public static final String DOMAIN_CODE = "strategy_domain";

    public static final String CONDITION_CATALOG = "strategy_condition_catalog";
    public static final String ACTION_CATALOG = "strategy_action_catalog";
    public static final String COMBINE = "strategy_combine";
    public static final String ALLOWED_MODES = "strategy_allowed_modes";

    public static final String MATCH_OPTIONS = """
            [{"label":"有一条成立","value":"ANY"},{"label":"全部成立","value":"ALL"}]""";
    public static final String COMBINE_OPTIONS = """
            [{"label":"全部返回","value":"ALL"},{"label":"只取第一条","value":"FIRST"}]""";
    public static final String KIND_OPTIONS = """
            [{"label":"域","value":"DOMAIN"},{"label":"策略","value":"STRATEGY"},{"label":"条件","value":"CONDITION"}]""";

    private StrategyRecordFields() {
    }
}
