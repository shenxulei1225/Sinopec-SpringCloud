package cn.cheers.x.module.dynamicbusiness.service.push;

/**
 * 认出这场订阅是哪个画面发起的。
 * 对象列只写订阅方的菜单名。不写谁的名字，也不写正在看哪一次执行。
 * 不负责连接消息服务，也不新建事件主题。
 */
public final class PushSubscriptionOrigin {

    static final String PATROL_LAYER = "patrol-layer";
    /** 场站实时监控里的设备图层。订阅方仍是这个菜单。 */
    static final String EQUIPMENT_LAYER = "equipment-layer";
    /** 场站实时监控里的告警图层。订阅方仍是这个菜单。 */
    static final String ALARM_LAYER = "alarm-layer";
    /** 场站实时监控里的安防图层。订阅方仍是这个菜单。 */
    static final String SECURITY_LAYER = "security-layer";
    /** 场站实时监控里的应急指挥图层。订阅方仍是这个菜单。 */
    static final String EMERGENCY_LAYER = "emergency-layer";

    private PushSubscriptionOrigin() {
    }

    /**
     * 巡检、设备、告警、安防、应急指挥图层的订阅方都是菜单「场站实时监控」。
     * 网关回调没有画面名时，巡检主题、应急主题，以及开门、关门、已经进出，仍算这个画面。
     * 认不出的画面返回空，调用方不写入订阅行。
     */
    public static String subscriberName(String place, String topic) {
        if (PATROL_LAYER.equals(place) || EQUIPMENT_LAYER.equals(place) || ALARM_LAYER.equals(place)
                || SECURITY_LAYER.equals(place) || EMERGENCY_LAYER.equals(place)) {
            return PushCatalogCodes.STATION_LIVE_MONITOR;
        }
        if ((place == null || place.isBlank()) && (isPatrolTopic(topic) || isSecurityTopic(topic) || isEmergencyTopic(topic))) {
            return PushCatalogCodes.STATION_LIVE_MONITOR;
        }
        return null;
    }

    private static boolean isPatrolTopic(String topic) {
        if (topic == null || topic.isBlank()) {
            return false;
        }
        String value = topic.trim();
        return value.startsWith("inspection/execution/") || value.startsWith("inspection/device/");
    }

    /** 应急指挥这一起事件下面的动作。 */
    private static boolean isEmergencyTopic(String topic) {
        if (topic == null || topic.isBlank()) {
            return false;
        }
        return topic.trim().startsWith("emergency/");
    }

    /** 开门、关门、已经进出。识别到车还没放行的那一句不算安防图层。 */
    private static boolean isSecurityTopic(String topic) {
        if (topic == null || topic.isBlank()) {
            return false;
        }
        String value = topic.trim();
        return value.startsWith("access/door/open/")
                || value.startsWith("access/door/close/")
                || value.startsWith("vehicle/pass/done/");
    }
}
