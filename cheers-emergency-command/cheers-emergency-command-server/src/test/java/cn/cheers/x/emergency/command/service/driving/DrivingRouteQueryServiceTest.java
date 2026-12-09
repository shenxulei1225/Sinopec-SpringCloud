package cn.cheers.x.emergency.command.service.driving;

import cn.cheers.x.emergency.command.controller.admin.vo.DrivingRouteRespVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DrivingRouteQueryServiceTest {

    @Test
    void amapConvertsBackToEarthCoordinatesAndReusesTheSamePair() {
        AtomicInteger calls = new AtomicInteger();
        DrivingRouteQueryService service = serviceWith(
                new DrivingMapCredential("amap", "amap-key"),
                (token, originLongitude, originLatitude, destinationLongitude, destinationLatitude) -> {
                    calls.incrementAndGet();
                    assertEquals("amap-key", token);
                    return new AmapDrivingResponseParser.Parsed(
                            List.of(
                                    new double[] { originLongitude, originLatitude },
                                    new double[] { destinationLongitude, destinationLatitude }),
                            8600,
                            1080);
                },
                (token, originLongitude, originLatitude, destinationLongitude, destinationLatitude) -> {
                    throw new AssertionError("baidu");
                });
        DrivingRouteRespVO first = service.plan(113.625, 34.746, 113.700, 34.800);
        DrivingRouteRespVO second = service.plan(113.625, 34.746, 113.700, 34.800);
        assertEquals(1, calls.get());
        assertEquals(8600, first.getDistanceMeters());
        assertEquals(1080, first.getDurationSeconds());
        assertEquals(2, first.getPoints().size());
        assertEquals(113.625, first.getPoints().get(0).getLongitude(), 1e-4);
        assertEquals(34.746, first.getPoints().get(0).getLatitude(), 1e-4);
        assertEquals(first.getDistanceMeters(), second.getDistanceMeters());
    }

    @Test
    void baiduSendsEarthCoordinates() {
        AtomicInteger calls = new AtomicInteger();
        DrivingRouteQueryService service = serviceWith(
                new DrivingMapCredential("baidu", "baidu-key"),
                (token, originLongitude, originLatitude, destinationLongitude, destinationLatitude) -> {
                    throw new AssertionError("amap");
                },
                (token, originLongitude, originLatitude, destinationLongitude, destinationLatitude) -> {
                    calls.incrementAndGet();
                    assertEquals("baidu-key", token);
                    assertEquals(113.625, originLongitude, 1e-9);
                    assertEquals(34.746, originLatitude, 1e-9);
                    return new AmapDrivingResponseParser.Parsed(
                            List.of(new double[] { originLongitude, originLatitude }, new double[] { 113.70, 34.80 }),
                            9000,
                            1200);
                });
        DrivingRouteRespVO route = service.plan(113.625, 34.746, 113.700, 34.800);
        assertEquals(1, calls.get());
        assertEquals(9000, route.getDistanceMeters());
        assertEquals(2, route.getPoints().size());
    }

    @Test
    void samePlaceDoesNotAskTheMap() {
        AtomicInteger calls = new AtomicInteger();
        DrivingRouteQueryService service = serviceWith(
                null,
                (token, originLongitude, originLatitude, destinationLongitude, destinationLatitude) -> {
                    calls.incrementAndGet();
                    return null;
                },
                (token, originLongitude, originLatitude, destinationLongitude, destinationLatitude) -> {
                    calls.incrementAndGet();
                    return null;
                });
        DrivingRouteRespVO route = service.plan(113.625, 34.746, 113.625, 34.746);
        assertEquals(0, calls.get());
        assertEquals(0L, route.getDistanceMeters());
        assertEquals(1, route.getPoints().size());
    }

    @Test
    void missingCoordinateIsRejected() {
        DrivingRouteQueryService service = new DrivingRouteQueryService();
        ServiceException ex = assertThrows(ServiceException.class, () -> service.plan(null, 34.0, 113.0, 34.0));
        assertEquals("请给出出发位置和到达位置", ex.getMessage());
    }

    @Test
    void missingCredentialDoesNotAskTheMap() {
        AtomicInteger calls = new AtomicInteger();
        DrivingRouteQueryService service = serviceWith(
                null,
                (token, originLongitude, originLatitude, destinationLongitude, destinationLatitude) -> {
                    calls.incrementAndGet();
                    return null;
                },
                (token, originLongitude, originLatitude, destinationLongitude, destinationLatitude) -> {
                    calls.incrementAndGet();
                    return null;
                });
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.plan(113.625, 34.746, 113.700, 34.800));
        assertEquals("还没有配置驾车路线服务", ex.getMessage());
        assertEquals(0, calls.get());
    }

    private static DrivingRouteQueryService serviceWith(DrivingMapCredential credential, AmapDrivingFetch amap,
            BaiduDrivingFetch baidu) {
        DrivingRouteQueryService service = new DrivingRouteQueryService();
        service.useCredentials(() -> credential);
        service.useAmap(amap);
        service.useBaidu(baidu);
        return service;
    }
}
