package cn.cheers.x.module.dynamicbusiness.service.alarm;

/**
 * 告警记录目录的平台字段编码。
 *
 * <p>负责：让运行时按迁移已写下的全称式编码读取告警记录字段。</p>
 * <p>不负责：创建字段、按中文名称找编码、运行时补建目录。</p>
 * <p>禁止：新增 {@code F-} 随机码或序号码常量。</p>
 */
public final class AlarmFieldCodes {

    public static final String DIRECTORY = "alarm";

    public static final String TIME = "alarm_time";
    public static final String LEVEL = "alarm_level";
    public static final String TYPE = "alarm_type";
    public static final String CONTENT = "alarm_content";
    public static final String HANDLING_STATUS = "alarm_handling_status";
    public static final String REVIEW_STATUS = "alarm_review_status";
    public static final String HANDLING_TRACE = "alarm_handling_trace";
    public static final String DEVICE = "alarm_device";
    public static final String LOCATION = "alarm_location";
    public static final String POINT = "alarm_point";
    public static final String TRIGGER_VALUE = "alarm_trigger_value";
    public static final String THRESHOLD = "alarm_threshold";
    public static final String SHELVED_UNTIL = "alarm_shelved_until";
    public static final String SCENE_OBJECTS = "alarm_scene_objects";
    public static final String CAUSE = "alarm_cause";
    public static final String CONSEQUENCE = "alarm_consequence";
    public static final String LINKAGE_NOTE = "alarm_linkage_note";
    public static final String RESPONSE_TIME = "alarm_response_time";

    private AlarmFieldCodes() {
    }
}
