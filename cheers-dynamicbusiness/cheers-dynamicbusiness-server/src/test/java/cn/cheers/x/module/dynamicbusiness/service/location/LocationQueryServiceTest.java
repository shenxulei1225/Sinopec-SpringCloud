package cn.cheers.x.module.dynamicbusiness.service.location;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.location.dto.LocationWithinReqDTO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 坐标怎么认、区域不合法时怎么拒绝。不连数据库。
 */
class LocationQueryServiceTest {

    @Test
    void coordinateObjectWinsOverSplitColumns() {
        EntityRespDTO record = new EntityRespDTO();
        record.setCustomFields(Map.of("coordinate_gis", Map.of("longitude", 114.3, "latitude", 30.5)));
        record.setBaseFields(Map.of("longitude", 1, "latitude", 2));
        double[] point = LocationQueryService.pointOf(record, "coordinate_gis");
        assertEquals(114.3, point[0]);
        assertEquals(30.5, point[1]);
    }

    @Test
    void splitColumnsUsedWhenCoordinateFieldIsEmpty() {
        EntityRespDTO record = new EntityRespDTO();
        record.setBaseFields(Map.of("longitude", 114.3, "latitude", 30.6));
        double[] point = LocationQueryService.pointOf(record, "coordinate_gis");
        assertEquals(114.3, point[0]);
        assertEquals(30.6, point[1]);
    }

    @Test
    void halfCoordinateIsNotAPoint() {
        EntityRespDTO record = new EntityRespDTO();
        record.setBaseFields(Map.of("longitude", 114.3));
        assertNull(LocationQueryService.pointOf(record, "coordinate_gis"));
    }

    @Test
    void samePointDistanceIsZero() {
        assertEquals(0, LocationGeometry.straightLineKm(114.3, 30.5, 114.3, 30.5));
    }

    @Test
    void rejectsMissingArea() {
        LocationWithinReqDTO req = new LocationWithinReqDTO();
        req.setCatalogs(List.of("facility"));
        ServiceException ex = assertThrows(ServiceException.class, () -> new LocationQueryService().within(req));
        assertTrue(ex.getMessage().contains("圆心或地图范围"));
    }
}
