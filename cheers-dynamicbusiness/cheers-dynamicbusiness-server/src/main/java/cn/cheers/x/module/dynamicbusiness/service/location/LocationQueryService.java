package cn.cheers.x.module.dynamicbusiness.service.location;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.location.dto.LocationHitDTO;
import cn.cheers.x.module.dynamicbusiness.api.location.dto.LocationWithinReqDTO;
import cn.cheers.x.module.dynamicbusiness.service.datapermission.DataScopeQueryService;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityRpcFacadeService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 按区域列出已有坐标的记录（LBS）。
 *
 * 管什么：调用方给出目录和区域，返回登录人能看见、并且坐标落在区域内的记录。
 * 不管什么：不写坐标。不把另一条记录的坐标借过来。不按应急目录做分组。
 * 禁止：缺坐标时编一个点；半径或画面不合法时仍返回全部。
 */
@Service
public class LocationQueryService {

    static final String DEFAULT_COORDINATE_FIELD = "coordinate_gis";

    @Resource
    private EntityRpcFacadeService entityRpcFacadeService;
    @Resource
    private DataScopeQueryService dataScopeQueryService;

    /**
     * @return 给了圆心时按距离从近到远；只给画面时按目录和名称。没写坐标的不在结果里
     */
    public List<LocationHitDTO> within(LocationWithinReqDTO req) {
        Area area = requireArea(req);
        String field = StringUtils.hasText(req.getCoordinateField())
                ? req.getCoordinateField().trim()
                : DEFAULT_COORDINATE_FIELD;
        List<LocationHitDTO> hits = new ArrayList<>();
        for (String catalog : catalogs(req)) {
            hits.addAll(hitsInCatalog(catalog, field, area));
        }
        hits.sort(area.hasCenter()
                ? Comparator.comparing(LocationHitDTO::getDistanceKm, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(LocationHitDTO::getCatalog, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(LocationHitDTO::getName, Comparator.nullsLast(Comparator.naturalOrder()))
                : Comparator.comparing(LocationHitDTO::getCatalog, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(LocationHitDTO::getName, Comparator.nullsLast(Comparator.naturalOrder())));
        return hits;
    }

    private List<LocationHitDTO> hitsInCatalog(String catalog, String field, Area area) {
        List<EntityRespDTO> records = entityRpcFacadeService.list(catalog, null);
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (EntityRespDTO record : records) {
            if (record != null && record.getId() != null) {
                ids.add(record.getId());
            }
        }
        Set<Long> visible = new HashSet<>(dataScopeQueryService.retainVisible(catalog, ids));
        List<LocationHitDTO> hits = new ArrayList<>();
        for (EntityRespDTO record : records) {
            if (record == null || record.getId() == null || !visible.contains(record.getId())) {
                continue;
            }
            double[] point = pointOf(record, field);
            if (point == null || !area.contains(point[0], point[1])) {
                continue;
            }
            LocationHitDTO hit = new LocationHitDTO();
            hit.setCatalog(catalog);
            hit.setId(record.getId());
            hit.setName(nameOf(record));
            hit.setLongitude(point[0]);
            hit.setLatitude(point[1]);
            if (area.hasCenter()) {
                hit.setDistanceKm(LocationGeometry.straightLineKm(
                        area.centerLongitude, area.centerLatitude, point[0], point[1]));
            }
            hits.add(hit);
        }
        return hits;
    }

    /**
     * 先读指定的坐标字段。没有完整经纬度时，再读这条记录上已经分开保存的经度、纬度。
     * 只填了一半不算有位置。
     */
    static double[] pointOf(EntityRespDTO record, String field) {
        double[] fromField = asPoint(value(record, field));
        if (fromField != null) {
            return fromField;
        }
        Double longitude = number(value(record, "longitude"));
        Double latitude = number(value(record, "latitude"));
        if (longitude == null || latitude == null) {
            return null;
        }
        return new double[]{longitude, latitude};
    }

    private static double[] asPoint(Object raw) {
        if (!(raw instanceof Map<?, ?> point)) {
            return null;
        }
        Double longitude = number(point.get("longitude"));
        Double latitude = number(point.get("latitude"));
        if (longitude == null || latitude == null) {
            return null;
        }
        return new double[]{longitude, latitude};
    }

    private static Object value(EntityRespDTO record, String field) {
        if (record.getCustomFields() != null && record.getCustomFields().get(field) != null) {
            return record.getCustomFields().get(field);
        }
        if (record.getBaseFields() != null) {
            return record.getBaseFields().get(field);
        }
        return null;
    }

    private static String nameOf(EntityRespDTO record) {
        Object raw = record.getBaseFields() == null ? null : record.getBaseFields().get("name");
        return raw == null ? null : String.valueOf(raw);
    }

    private static Double number(Object raw) {
        if (raw instanceof Number value) {
            return value.doubleValue();
        }
        if (raw instanceof String value && StringUtils.hasText(value)) {
            try {
                return Double.valueOf(value.trim());
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    private static List<String> catalogs(LocationWithinReqDTO req) {
        List<String> catalogs = new ArrayList<>();
        for (String catalog : req.getCatalogs()) {
            if (!StringUtils.hasText(catalog)) {
                continue;
            }
            String code = catalog.trim();
            if (!catalogs.contains(code)) {
                catalogs.add(code);
            }
        }
        if (catalogs.isEmpty()) {
            throw new ServiceException(400, "请选择要查的目录");
        }
        return catalogs;
    }

    private static Area requireArea(LocationWithinReqDTO req) {
        boolean hasLng = req.getCenterLongitude() != null;
        boolean hasLat = req.getCenterLatitude() != null;
        if (hasLng != hasLat) {
            throw new ServiceException(400, "圆心要同时给出经度和纬度");
        }
        if (req.getRadiusKm() != null && !hasLng) {
            throw new ServiceException(400, "半径要和圆心一起给");
        }
        if (req.getRadiusKm() != null && req.getRadiusKm() <= 0) {
            throw new ServiceException(400, "半径必须大于 0");
        }
        boolean anyBound = req.getWest() != null || req.getSouth() != null
                || req.getEast() != null || req.getNorth() != null;
        boolean fullBound = req.getWest() != null && req.getSouth() != null
                && req.getEast() != null && req.getNorth() != null;
        if (anyBound && !fullBound) {
            throw new ServiceException(400, "地图范围要写全西、南、东、北");
        }
        if (fullBound && (req.getWest() >= req.getEast() || req.getSouth() >= req.getNorth())) {
            throw new ServiceException(400, "地图范围的西要小于东，南要小于北");
        }
        if (!hasLng && !fullBound) {
            throw new ServiceException(400, "请给出圆心或地图范围");
        }
        return new Area(hasLng, req.getCenterLongitude(), req.getCenterLatitude(), req.getRadiusKm(),
                fullBound, req.getWest(), req.getSouth(), req.getEast(), req.getNorth());
    }

    private record Area(boolean hasCenter, Double centerLongitude, Double centerLatitude, Double radiusKm,
                         boolean hasBounds, Double west, Double south, Double east, Double north) {

        boolean contains(double lng, double lat) {
            if (hasBounds && !LocationGeometry.insideBounds(lng, lat, west, south, east, north)) {
                return false;
            }
            if (!hasCenter || radiusKm == null) {
                return true;
            }
            return LocationGeometry.straightLineKm(centerLongitude, centerLatitude, lng, lat) <= radiusKm;
        }
    }
}
