package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EmergencyCommandFlowTest {

    private static final String GRAPH = "{\"nodes\":["
            + "{\"id\":\"s\",\"label\":\"发现事件\",\"items\":[]},"
            + "{\"id\":\"list\",\"label\":\"预警事项\",\"items\":[\"通报信息\",\"建立应急通讯\"]}"
            + "],\"edges\":[]}";

    @Test
    void acceptsTheBoxLabelOrOneWrittenItem() {
        assertEquals("发现事件", EmergencyCommandFlow.timelineText(GRAPH, "s", "发现事件"));
        assertEquals("通报信息", EmergencyCommandFlow.timelineText(GRAPH, "list", "通报信息"));
    }

    @Test
    void rejectsABoxOrItemThatIsNotOnThePlan() {
        assertThrows(ServiceException.class, () -> EmergencyCommandFlow.timelineText(GRAPH, "missing", "发现事件"));
        assertThrows(ServiceException.class, () -> EmergencyCommandFlow.timelineText(GRAPH, "list", "临时加一条"));
        assertThrows(ServiceException.class, () -> EmergencyCommandFlow.timelineText(null, "s", "发现事件"));
    }
}
