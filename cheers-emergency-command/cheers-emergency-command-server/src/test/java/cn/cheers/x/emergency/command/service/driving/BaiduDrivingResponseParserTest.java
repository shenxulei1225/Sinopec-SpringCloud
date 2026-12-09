package cn.cheers.x.emergency.command.service.driving;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BaiduDrivingResponseParserTest {

    @Test
    void readsFirstRouteAndSkipsRepeatedJoint() {
        String body = """
                {"status":0,"message":"ok","result":{"routes":[{"distance":8600,"duration":1080,"steps":[
                  {"path":"113.650000,34.760000;113.660000,34.770000"},
                  {"path":"113.660000,34.770000;113.670000,34.780000"}
                ]}]}}
                """;
        AmapDrivingResponseParser.Parsed parsed = BaiduDrivingResponseParser.parse(body);
        assertEquals(8600, parsed.distanceMeters());
        assertEquals(1080, parsed.durationSeconds());
        assertEquals(3, parsed.points().size());
        assertEquals(1, parsed.spans().size());
        assertEquals(DrivingTrafficSpans.UNKNOWN, parsed.spans().get(0).traffic());
    }

    @Test
    void splitsAStepByTrafficCountsAndKeepsTheJoint() {
        String body = """
                {"status":0,"result":{"routes":[{"distance":1000,"duration":120,"steps":[
                  {"path":"113.650000,34.760000;113.660000,34.770000;113.670000,34.780000;113.680000,34.790000;113.690000,34.800000",
                   "traffic_condition":[{"status":1,"geo_cnt":3},{"status":3,"geo_cnt":2}]}
                ]}]}}
                """;
        AmapDrivingResponseParser.Parsed parsed = BaiduDrivingResponseParser.parse(body);
        assertEquals(2, parsed.spans().size());
        assertEquals(DrivingTrafficSpans.SMOOTH, parsed.spans().get(0).traffic());
        assertEquals(3, parsed.spans().get(0).points().size());
        assertEquals(DrivingTrafficSpans.CONGESTED, parsed.spans().get(1).traffic());
        assertEquals(113.67, parsed.spans().get(1).points().get(0)[0]);
        assertEquals(113.69, parsed.spans().get(1).points().get(2)[0]);
    }

    @Test
    void invalidKeyAndEmptyRoute() {
        ServiceException invalid = assertThrows(ServiceException.class,
                () -> BaiduDrivingResponseParser.parse("{\"status\":5,\"message\":\"ak\"}"));
        assertEquals("驾车路线服务密钥无效", invalid.getMessage());
        ServiceException empty = assertThrows(ServiceException.class,
                () -> BaiduDrivingResponseParser.parse("{\"status\":0,\"result\":{\"routes\":[]}}"));
        assertEquals("没有规划出驾车路线", empty.getMessage());
        ServiceException disabled = assertThrows(ServiceException.class,
                () -> BaiduDrivingResponseParser.parse("{\"status\":240,\"message\":\"APP 服务被禁用\"}"));
        assertEquals("百度这把密钥没有开通驾车路线服务", disabled.getMessage());
    }
}
