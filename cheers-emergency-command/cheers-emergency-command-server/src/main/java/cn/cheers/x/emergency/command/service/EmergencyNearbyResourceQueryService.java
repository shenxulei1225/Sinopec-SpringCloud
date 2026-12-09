package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyNearbyResourceRespVO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityCategoryMembershipDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 指挥页右上角名单：以事件中心为圆心，按直线距离从近到远列出一本目录。
 *
 * 管什么：
 * - 只打开应急资源、外部救援资源、应急队伍这三本。一次只列其中一本。
 * - 一条记录归在几个分类下时，取分类树上先出现的那个分类名。
 * - 外部救援的分组名就是用户在这本目录里创建的分类名。不改写成固定的几类。没挂分类的记录分组名为空。
 * - 能看到这起事件的人，就能看到它周边全部记录。不按所属场站或登录人的数据范围收窄。
 * - 必须给出大于 0 的半径。只留这个半径内、有位置的资源。没有不限距离。没填位置的不列出。
 * - 挂在场站、自己没写坐标的资源，用这座场站的坐标算距离。标明放在仓库的，只用自己的坐标。
 * - 不标预案是否需要。预案要求和现有的对照见 EmergencyResourceGapQueryService。
 *
 * 不管什么：不写任何数据。事件没有中心点时直接拒绝。仓库没有坐标时不拿场站坐标顶上。
 */
@Service
public class EmergencyNearbyResourceQueryService {

    private static final double EARTH_RADIUS_KM = 6371.0088;

    @Resource
    private DynamicRecordGateway records;

    /**
     * @param eventId 应急事件编号；登录人看不到这起事件时 403
     * @param radiusKm 半径（公里），必须大于 0
     * @param catalog 应急资源、外部救援资源或应急队伍；空着打开应急资源
     * @return 这个半径内、有位置的资源，从近到远
     */
    public List<EmergencyNearbyResourceRespVO> listNearby(String eventId, Double radiusKm, String catalog) {
        if (radiusKm == null || radiusKm <= 0) {
            throw new ServiceException(400, "请选择范围");
        }
        String catalogCode = requireNearbyCatalog(catalog);
        EventAnchor anchor = requireEventAnchor(eventId);
        Map<Long, double[]> facilityPoints = new HashMap<>();
        Map<Long, String> kindById = firstCategoryNames(records.categoryMembership(catalogCode));
        List<EmergencyNearbyResourceRespVO> rows = new ArrayList<>();
        for (EntityRespDTO resource : records.listAll(catalogCode)) {
            String kind = kindById.get(resource.getId());
            EmergencyNearbyResourceRespVO row = toRow(resource, kind, anchor, facilityPoints);
            if (row.getDistanceKm() != null && row.getDistanceKm() <= radiusKm) {
                rows.add(row);
            }
        }
        rows.sort(Comparator
                .comparing(EmergencyNearbyResourceRespVO::getDistanceKm, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(EmergencyNearbyResourceRespVO::getName, Comparator.nullsLast(Comparator.naturalOrder())));
        return rows;
    }

    private record EventAnchor(double[] point) {
    }

    private EventAnchor requireEventAnchor(String eventId) {
        Long id = parseEventId(eventId);
        records.assertVisible(EmergencyCommandFields.EVENT_CATALOG, id);
        EntityRespDTO event = records.get(id, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            throw new ServiceException(404, "应急事件不存在");
        }
        Map<String, Object> base = event.getBaseFields() == null ? Map.of() : event.getBaseFields();
        Double longitude = number(base.get(EmergencyCommandFields.LONGITUDE));
        Double latitude = number(base.get(EmergencyCommandFields.LATITUDE));
        if (longitude == null || latitude == null) {
            throw new ServiceException(400, "这起事件还没有位置，请先补上事件中心点");
        }
        return new EventAnchor(new double[]{longitude, latitude});
    }

    /** 记录 → 它归在的第一个分类的名称。没归类的记录不在结果里。 */
    private static Map<Long, String> firstCategoryNames(EntityCategoryMembershipDTO membership) {
        Map<Long, String> nameById = new HashMap<>();
        for (EntityCategoryMembershipDTO.Node node : membership.getCategories()) {
            if (node.getId() != null && StringUtils.hasText(node.getName())) {
                nameById.put(node.getId(), node.getName().trim());
            }
        }
        Map<Long, String> names = new HashMap<>();
        membership.getCategoryIdsByEntity().forEach((entityId, categoryIds) -> {
            for (Long categoryId : categoryIds) {
                String name = nameById.get(categoryId);
                if (name != null) {
                    names.put(entityId, name);
                    return;
                }
            }
        });
        return names;
    }

    /** 只允许右上角工具栏里的三本目录。 */
    private static String requireNearbyCatalog(String catalog) {
        String code = StringUtils.hasText(catalog) ? catalog.trim() : EmergencyCommandFields.RESOURCE_CATALOG;
        if (EmergencyCommandFields.RESOURCE_CATALOG.equals(code)
                || EmergencyCommandFields.TEAM_CATALOG.equals(code)
                || EmergencyCommandFields.EXTERNAL_CATALOG.equals(code)) {
            return code;
        }
        throw new ServiceException(400, "周边名单只打开应急资源、外部救援资源或应急队伍");
    }

    /** 分类名来自这本目录的分类树；没挂分类时为空，页面不写「未归类」。 */
    private EmergencyNearbyResourceRespVO toRow(EntityRespDTO resource, String kind, EventAnchor anchor,
                                                Map<Long, double[]> facilityPoints) {
        Map<String, Object> base = resource.getBaseFields() == null ? Map.of() : resource.getBaseFields();
        Map<String, Object> custom = resource.getCustomFields() == null ? Map.of() : resource.getCustomFields();
        EmergencyNearbyResourceRespVO row = new EmergencyNearbyResourceRespVO();
        row.setId(resource.getId());
        row.setName(RecordFields.name(resource));
        row.setKind(kind);
        row.setAvailableQuantity(number(base.get(EmergencyCommandFields.RESOURCE_AVAILABLE)));
        row.setTotalQuantity(number(base.get(EmergencyCommandFields.RESOURCE_TOTAL)));
        boolean warehouse = EmergencyCommandFields.STORAGE_WAREHOUSE.equals(text(custom.get(EmergencyCommandFields.STORAGE_PLACE)));
        fillLocation(row, base, custom, anchor.point());
        if (warehouse) {
            row.setPlace("仓库");
        } else {
            Long facilityId = FacilityOwningFieldCodes.extractId(
                    base.get(FacilityOwningFieldCodes.FIELD_CODE) != null
                            ? base.get(FacilityOwningFieldCodes.FIELD_CODE)
                            : custom.get(FacilityOwningFieldCodes.FIELD_CODE));
            if (facilityId != null) {
                row.setPlace("场站");
                if (row.getDistanceKm() == null) {
                    double[] point = facilityPoint(facilityId, facilityPoints);
                    if (point != null) {
                        row.setLongitude(point[0]);
                        row.setLatitude(point[1]);
                        row.setDistanceKm(straightLineKm(anchor.point()[0], anchor.point()[1], point[0], point[1]));
                    }
                }
            }
        }
        return row;
    }

    /** 场站自己的坐标。这场站没有坐标时记空，后面的资源不再查一次。 */
    private double[] facilityPoint(Long facilityId, Map<Long, double[]> cache) {
        if (cache.containsKey(facilityId)) {
            return cache.get(facilityId);
        }
        EntityRespDTO facility = records.get(facilityId, FacilityOwningFieldCodes.TARGET_ENTITY_TYPE);
        double[] point = null;
        if (facility != null && facility.getBaseFields() != null) {
            Double longitude = number(facility.getBaseFields().get(EmergencyCommandFields.LONGITUDE));
            Double latitude = number(facility.getBaseFields().get(EmergencyCommandFields.LATITUDE));
            if (longitude != null && latitude != null) {
                point = new double[]{longitude, latitude};
            }
        }
        cache.put(facilityId, point);
        return point;
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    /** 先认坐标点，没有再认经度纬度。两处都空着就不算距离。 */
    private static void fillLocation(EmergencyNearbyResourceRespVO row, Map<String, Object> base,
                                     Map<String, Object> custom, double[] center) {
        if (fillFromPoint(row, base.get(EmergencyCommandFields.RESOURCE_COORDINATE), center)) {
            return;
        }
        if (fillFromPoint(row, custom.get(EmergencyCommandFields.RESOURCE_COORDINATE), center)) {
            return;
        }
        Double longitude = firstNumber(base.get(EmergencyCommandFields.LONGITUDE), custom.get(EmergencyCommandFields.LONGITUDE));
        Double latitude = firstNumber(base.get(EmergencyCommandFields.LATITUDE), custom.get(EmergencyCommandFields.LATITUDE));
        if (longitude == null || latitude == null) {
            return;
        }
        row.setLongitude(longitude);
        row.setLatitude(latitude);
        row.setDistanceKm(straightLineKm(center[0], center[1], longitude, latitude));
    }

    private static boolean fillFromPoint(EmergencyNearbyResourceRespVO row, Object raw, double[] center) {
        if (!(raw instanceof Map<?, ?> point)) {
            return false;
        }
        Double longitude = number(point.get("longitude"));
        Double latitude = number(point.get("latitude"));
        if (longitude == null || latitude == null) {
            return false;
        }
        row.setLongitude(longitude);
        row.setLatitude(latitude);
        row.setDistanceKm(straightLineKm(center[0], center[1], longitude, latitude));
        return true;
    }

    private static Double firstNumber(Object primary, Object fallback) {
        Double value = number(primary);
        return value != null ? value : number(fallback);
    }

    /** 球面直线距离（公里），保留两位小数。 */
    static double straightLineKm(double lng1, double lat1, double lng2, double lat2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double km = 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(a)));
        return Math.round(km * 100) / 100.0;
    }

    private static Long parseEventId(String raw) {
        try {
            return Long.valueOf(raw.trim());
        } catch (RuntimeException ex) {
            throw new ServiceException(400, "事件编号不正确");
        }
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
}
