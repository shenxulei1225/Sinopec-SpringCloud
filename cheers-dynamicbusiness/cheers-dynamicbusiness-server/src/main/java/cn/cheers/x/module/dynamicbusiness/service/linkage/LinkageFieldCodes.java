package cn.cheers.x.module.dynamicbusiness.service.linkage;

/**
 * 联动配置的平台字段编码。
 *
 * <p>负责：让运行时按全称式平台编码读取联动四格。</p>
 * <p>不负责：创建字段、按中文名称找列。</p>
 * <p>禁止：写回 {@code F-} 随机码。</p>
 */
public final class LinkageFieldCodes {

    public static final String DOMAIN_ALARM = "alarm";
    public static final String LINKAGE_DIRECTORY = "linkage";

    /** 联动事件。事件主题的标准多引用。 */
    public static final String EVENT_TOPICS = "linkage_event_topics";
    /** 触发方式。当前只执行任一事件触发。 */
    public static final String TRIGGER_MODE = "linkage_trigger_mode";
    /** 联动方式。一行一组条件和多个动作的 JSON。 */
    public static final String MODE = "linkage_mode";
    /** 执行动作。详情画在联动方式每一行右边，值写在联动方式 JSON 里。 */
    public static final String ACTION = "linkage_action";
    /** 执行方式。自动执行或人工确认后执行。空着按自动执行。 */
    public static final String EXECUTION = "linkage_execution";
    /** 联动来源。 */
    public static final String SOURCE = "linkage_source";
    /** 配对依据。 */
    public static final String MATCH_KEY = "linkage_match_key";
    /** 配对填到。 */
    public static final String MATCH_TARGET = "linkage_match_target";
    /**
     * 可选：事件匹配后要执行的业务操作编码。
     * 与 {@link #OPERATION_ENTITY_TYPE} 一起用；目标记录编号取事件上的来源实体编号。
     */
    public static final String OPERATION_CODE = "linkage_operation_code";
    /**
     * 可选：业务操作所在目录注册编码。
     * 例如告警关闭后要改另一本目录时填写。
     */
    public static final String OPERATION_ENTITY_TYPE = "linkage_operation_entity_type";

    public static final String TRIGGER_ANY = "ANY";
    public static final String EXECUTION_AUTO = "AUTO";
    public static final String EXECUTION_CONFIRM = "CONFIRM";
    public static final String TARGET_EQUIPMENT = "equipment";
    public static final String TARGET_ACTION = "action";

    private LinkageFieldCodes() {
    }
}
