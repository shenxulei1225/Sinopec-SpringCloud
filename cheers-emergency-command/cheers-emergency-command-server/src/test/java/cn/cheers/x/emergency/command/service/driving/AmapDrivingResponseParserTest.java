package cn.cheers.x.emergency.command.service.driving;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AmapDrivingResponseParserTest {

    @Test
    void readsFirstPathAndDropsTheRepeatedJoint() {
        String body = """
                {"status":"1","info":"OK","route":{"paths":[{"distance":"8600","duration":"1080","steps":[
                {"polyline":"113.630000,34.750000;113.640000,34.760000"},
                {"polyline":"113.640000,34.760000;113.650000,34.770000"}]}]}}
                """;
        AmapDrivingResponseParser.Parsed parsed = AmapDrivingResponseParser.parse(body);
        assertEquals(3, parsed.points().size());
        assertEquals(8600, parsed.distanceMeters());
        assertEquals(1080, parsed.durationSeconds());
        assertEquals(113.65, parsed.points().get(2)[0]);
        assertEquals(1, parsed.spans().size());
        assertEquals(DrivingTrafficSpans.UNKNOWN, parsed.spans().get(0).traffic());
    }

    @Test
    void readsSegmentTrafficAndLeavesUnknownWhenAPieceHasNoStatus() {
        String body = """
                {"status":"1","info":"OK","route":{"paths":[{"distance":"1000","duration":"120","steps":[
                {"polyline":"113.630000,34.750000;113.640000,34.760000;113.650000,34.770000",
                 "tmcs":[
                   {"status":"畅通","polyline":"113.630000,34.750000;113.640000,34.760000"},
                   {"status":"拥堵","polyline":"113.640000,34.760000;113.650000,34.770000"},
                   {"status":"未知","polyline":"113.650000,34.770000;113.660000,34.780000"}
                 ]}]}]}}
                """;
        AmapDrivingResponseParser.Parsed parsed = AmapDrivingResponseParser.parse(body);
        assertEquals(3, parsed.spans().size());
        assertEquals(DrivingTrafficSpans.SMOOTH, parsed.spans().get(0).traffic());
        assertEquals(DrivingTrafficSpans.CONGESTED, parsed.spans().get(1).traffic());
        assertEquals(DrivingTrafficSpans.UNKNOWN, parsed.spans().get(2).traffic());
        assertEquals(113.64, parsed.spans().get(1).points().get(0)[0]);
    }

    @Test
    void invalidKeyIsToldApartFromAMissingRoad() {
        ServiceException invalid = assertThrows(ServiceException.class,
                () -> AmapDrivingResponseParser.parse("{\"status\":\"0\",\"info\":\"INVALID_USER_KEY\"}"));
        assertEquals("驾车路线服务密钥无效", invalid.getMessage());
        ServiceException empty = assertThrows(ServiceException.class,
                () -> AmapDrivingResponseParser.parse("{\"status\":\"1\",\"route\":{\"paths\":[]}}"));
        assertEquals("没有规划出驾车路线", empty.getMessage());
    }
}
