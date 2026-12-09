package cn.cheers.x.module.dynamicbusiness.service.push;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PushSubscriptionOriginTest {

    @Test
    void patrolLayerIsTheStationLiveMonitor() {
        assertEquals(
                "场站实时监控",
                PushSubscriptionOrigin.subscriberName("patrol-layer", "inspection/execution/15/#"));
        assertEquals(
                "场站实时监控",
                PushSubscriptionOrigin.subscriberName(null, "inspection/device/dock-1/#"));
        assertEquals(
                "场站实时监控",
                PushSubscriptionOrigin.subscriberName("equipment-layer", "device/88/status"));
        assertEquals(
                "场站实时监控",
                PushSubscriptionOrigin.subscriberName("alarm-layer", "alarm/facility/1"));
        assertEquals(
                "场站实时监控",
                PushSubscriptionOrigin.subscriberName("security-layer", "vehicle/pass/done/12"));
        assertEquals(
                "场站实时监控",
                PushSubscriptionOrigin.subscriberName(null, "access/door/open/#"));
        assertEquals(
                "场站实时监控",
                PushSubscriptionOrigin.subscriberName(null, "access/door/close/18"));
        assertEquals(
                "场站实时监控",
                PushSubscriptionOrigin.subscriberName("emergency-layer", "emergency/16/#"));
        assertEquals(
                "场站实时监控",
                PushSubscriptionOrigin.subscriberName(null, "emergency/16/complete_step"));
    }

    @Test
    void unknownPlaceIsNotWritten() {
        assertNull(PushSubscriptionOrigin.subscriberName("other-page", "inspection/execution/15/#"));
        assertNull(PushSubscriptionOrigin.subscriberName(null, "alarm/facility/12"));
        assertNull(PushSubscriptionOrigin.subscriberName(null, "vehicle/pass/seen/12"));
    }
}
