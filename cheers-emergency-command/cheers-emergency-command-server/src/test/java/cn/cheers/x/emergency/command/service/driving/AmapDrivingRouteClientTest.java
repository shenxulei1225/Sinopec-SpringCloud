package cn.cheers.x.emergency.command.service.driving;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AmapDrivingRouteClientTest {

    @Test
    void emptyKeyStopsBeforeAnyRequest() {
        AmapDrivingRouteClient client = new AmapDrivingRouteClient();
        ServiceException ex = assertThrows(ServiceException.class,
                () -> client.fetchGcj("  ", 113.6, 34.7, 113.7, 34.8));
        assertEquals("还没有配置驾车路线服务", ex.getMessage());
    }
}
