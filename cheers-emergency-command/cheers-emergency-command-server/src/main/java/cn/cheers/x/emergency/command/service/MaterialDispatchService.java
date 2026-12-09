package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.DispatchStockPointRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.DispatchStockRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.MaterialLedgerRowRespVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.cheers.x.emergency.command.service.RecordFields.field;

/**
 * 物资管理与这一次调拨。
 *
 * <p>管什么：把标明救援的设备和站内应急资源合成清单。清单写在这起事件上。
 * 确认时设备按这一台写出库，站内应急资源扣可用数量。
 * <p>不管什么：不另建物资目录。不改按标签装车的那条出入库。
 * 处置方案还没有逐行物资时，不从一段文字里猜名称。
 * 右上角按半径看周边的名单不在这里收窄。
 * <p>禁止：打开页面或改建议时扣数量。同一件东西复制成第二条记录。
 * 调其他公司的场站。
 */
@Service
public class MaterialDispatchService {

    private static final String ORGANIZATION = "organization";
    private static final String FACILITY = "facility";
    private static final String PIPELINE = "pipeline";
    private static final int ORG_WALK_LIMIT = 8;

    @Resource
    private DynamicRecordGateway records;
    @Resource
    private EmergencyOrgLevelService orgLevels;

    /** 物资管理看到的全部设备和站内应急资源。数量仍在原记录上。 */
    public List<MaterialLedgerRowRespVO> ledger() {
        List<MaterialLedgerRowRespVO> rows = new ArrayList<>();
        for (EntityRespDTO equipment : records.listAll(EmergencyCommandFields.EQUIPMENT_CATALOG)) {
            rows.add(equipmentRow(equipment));
        }
        for (EntityRespDTO resource : records.listAll(EmergencyCommandFields.RESOURCE_CATALOG)) {
            rows.add(resourceRow(resource));
        }
        return rows;
    }

    /** 在原来的设备上标明或取消救援。不新建记录。 */
    public void markRescue(Long recordId, boolean marked) {
        EntityRespDTO equipment = require(recordId, EmergencyCommandFields.EQUIPMENT_CATALOG, "设备不存在");
        if (MaterialDispatchRules.alreadyOutbound(field(equipment, EmergencyCommandFields.RESCUE_OUTBOUND_EVENT))) {
            throw new ServiceException(400, "这台设备已经出库，不能改救援标明");
        }
        Map<String, Object> custom = new LinkedHashMap<>();
        custom.put(EmergencyCommandFields.RESCUE_MATERIAL, marked);
        records.update(equipment.getId(), EmergencyCommandFields.EQUIPMENT_CATALOG, null, custom, Map.of());
    }

    /** 改站内应急资源的可用数量。写回这一条，不另记一份。 */
    public void updateAvailable(Long recordId, int quantity) {
        if (quantity < 0) {
            throw new ServiceException(400, "可用数量不能为负");
        }
        EntityRespDTO resource = require(recordId, EmergencyCommandFields.RESOURCE_CATALOG, "应急物资不存在");
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put(EmergencyCommandFields.RESOURCE_AVAILABLE, quantity);
        records.update(resource.getId(), EmergencyCommandFields.RESOURCE_CATALOG, null, fields, Map.of());
    }

    /**
     * 这一次能调的存放点。只含这家公司里、标明救援且还没出库的设备，以及有可用数量的站内应急资源。
     * 公司从这起事件的场站或管线所属组织往上读，取设成公司的那一家。定不出公司时不列出任何存放点。
     * 方案上的逐行需求还没有时，需求是空的。
     */
    public DispatchStockRespVO stocks(String eventId) {
        EntityRespDTO event = requireEvent(eventId);
        DispatchStockRespVO result = new DispatchStockRespVO();
        result.setDemands(List.of());
        result.setDemandNote("处置方案还没有写下物资");
        Map<Long, String> levels = orgLevels.byOrganization();
        Long companyId = eventCompanyId(event, levels);
        result.setPoints(companyId == null ? List.of() : groupPoints(companyId, levels));
        return result;
    }

    /** 这起事件上已经保存的调拨清单。还没有时是空列表。 */
    public JSONArray plan(String eventId) {
        EntityRespDTO event = requireEvent(eventId);
        JSONArray plan = asArray(field(event, EmergencyCommandFields.DISPATCH_PLAN));
        return plan == null ? new JSONArray() : plan;
    }

    /** 保存清单。已出库的一处不能改数量。这一步不扣库存。 */
    public void savePlan(String eventId, JSONArray incoming) {
        EntityRespDTO event = requireResponding(eventId);
        JSONArray stored = asArray(field(event, EmergencyCommandFields.DISPATCH_PLAN));
        try {
            MaterialDispatchRules.assertConfirmedUnchanged(stored, incoming);
        } catch (IllegalArgumentException ex) {
            throw new ServiceException(400, ex.getMessage());
        }
        JSONArray next = keepConfirmed(stored, incoming == null ? new JSONArray() : incoming);
        Map<String, Object> custom = new LinkedHashMap<>();
        custom.put(EmergencyCommandFields.DISPATCH_PLAN, next);
        records.update(event.getId(), EmergencyCommandFields.EVENT_CATALOG, null, custom, Map.of());
    }

    /**
     * 确认还没出库的行。设备记下这一起事件，站内应急资源扣可用数量。
     * 数量不对时整批拒绝，原记录不变。
     */
    public void confirm(String eventId) {
        EntityRespDTO event = requireResponding(eventId);
        JSONArray plan = asArray(field(event, EmergencyCommandFields.DISPATCH_PLAN));
        if (plan == null || plan.isEmpty()) {
            throw new ServiceException(400, "还没有调拨");
        }
        Map<Long, String> levels = orgLevels.byOrganization();
        Long companyId = eventCompanyId(event, levels);
        if (companyId == null) {
            throw new ServiceException(400, "定不出这家公司，不能出库");
        }
        assertInCompany(plan, companyId, levels);
        StockMemory memory = new StockMemory();
        try {
            MaterialDispatchRules.assertConfirmable(plan, memory);
        } catch (IllegalArgumentException ex) {
            throw new ServiceException(400, ex.getMessage());
        }
        for (StockMemory.Change change : memory.changes) {
            if (MaterialDispatchRules.SOURCE_EQUIPMENT.equals(change.source)) {
                Map<String, Object> custom = new LinkedHashMap<>();
                custom.put(EmergencyCommandFields.RESCUE_OUTBOUND_EVENT, event.getId());
                records.update(change.recordId, EmergencyCommandFields.EQUIPMENT_CATALOG, null, custom, Map.of());
            } else {
                Map<String, Object> fields = new LinkedHashMap<>();
                fields.put(EmergencyCommandFields.RESOURCE_AVAILABLE, change.availableAfter);
                records.update(change.recordId, EmergencyCommandFields.RESOURCE_CATALOG, null, fields, Map.of());
            }
        }
        for (int i = 0; i < plan.size(); i++) {
            JSONObject order = plan.getJSONObject(i);
            if (order != null) {
                order.put("confirmed", true);
            }
        }
        Map<String, Object> custom = new LinkedHashMap<>();
        custom.put(EmergencyCommandFields.DISPATCH_PLAN, plan);
        records.update(event.getId(), EmergencyCommandFields.EVENT_CATALOG, null, custom, Map.of());
    }

    private List<DispatchStockPointRespVO> groupPoints(long companyId, Map<Long, String> levels) {
        Map<String, DispatchStockPointRespVO> points = new LinkedHashMap<>();
        Map<Long, EntityRespDTO> facilities = new LinkedHashMap<>();
        Map<Long, Long> companyByFacility = new LinkedHashMap<>();
        for (EntityRespDTO equipment : records.listAll(EmergencyCommandFields.EQUIPMENT_CATALOG)) {
            if (!MaterialDispatchRules.rescueMarked(field(equipment, EmergencyCommandFields.RESCUE_MATERIAL))) {
                continue;
            }
            if (MaterialDispatchRules.alreadyOutbound(field(equipment, EmergencyCommandFields.RESCUE_OUTBOUND_EVENT))) {
                continue;
            }
            addUnit(points, facilities, companyByFacility, companyId, levels,
                    equipment, MaterialDispatchRules.SOURCE_EQUIPMENT, 1);
        }
        for (EntityRespDTO resource : records.listAll(EmergencyCommandFields.RESOURCE_CATALOG)) {
            int available = integer(field(resource, EmergencyCommandFields.RESOURCE_AVAILABLE));
            if (available <= 0) {
                continue;
            }
            addUnit(points, facilities, companyByFacility, companyId, levels,
                    resource, MaterialDispatchRules.SOURCE_RESOURCE, available);
        }
        return new ArrayList<>(points.values());
    }

    /**
     * 站内物资收成一个物资点。点的名字是场站名，位置只用这座场站的坐标。
     * 物资自己的坐标不当成存放点。没挂场站的不单独成点，也不写分钟。
     * 作业区仓库的位置写在仓库点上。物资只记下自己属于哪个仓库点。
     * 场站往上的公司不是这起事件的公司时，这一处不进入存放点。
     */
    private void addUnit(Map<String, DispatchStockPointRespVO> points, Map<Long, EntityRespDTO> facilities,
                         Map<Long, Long> companyByFacility, long companyId, Map<Long, String> levels,
                         EntityRespDTO record, String source, int quantity) {
        boolean warehouse = EmergencyCommandFields.STORAGE_WAREHOUSE.equals(
                text(field(record, EmergencyCommandFields.STORAGE_PLACE)));
        if (warehouse) {
            addWarehouse(points, companyId, levels, record, source, quantity);
            return;
        }
        Long facilityId = FacilityOwningFieldCodes.extractId(field(record, FacilityOwningFieldCodes.FIELD_CODE));
        if (facilityId == null) {
            return;
        }
        Long stationCompany = companyByFacility.computeIfAbsent(facilityId, id -> {
            EntityRespDTO station = records.get(id, FACILITY);
            Long orgId = station == null
                    ? null
                    : FacilityOwningFieldCodes.extractId(field(station, "organization_id"));
            return companyAbove(orgId, levels);
        });
        if (stationCompany == null || stationCompany != companyId) {
            return;
        }
        EntityRespDTO facility = facilities.computeIfAbsent(facilityId, id -> records.get(id, FACILITY));
        String placeName = facility == null ? "" : text(RecordFields.name(facility));
        if (!StringUtils.hasText(placeName)) {
            return;
        }
        Double longitude = facilityCoordinate(facility, EmergencyCommandFields.LONGITUDE);
        Double latitude = facilityCoordinate(facility, EmergencyCommandFields.LATITUDE);
        String key = "facility:" + facilityId;
        DispatchStockPointRespVO point = points.get(key);
        if (point == null) {
            point = new DispatchStockPointRespVO();
            point.setId(facilityId.intValue());
            point.setName(placeName);
            point.setPlace("场站");
            point.setLongitude(longitude);
            point.setLatitude(latitude);
            point.setStocks(new ArrayList<>());
            points.put(key, point);
        }
        DispatchStockPointRespVO target = point;
        String name = StringUtils.hasText(RecordFields.name(record)) ? RecordFields.name(record) : "未命名物资";
        DispatchStockPointRespVO.Stock stock = target.getStocks().stream()
                .filter(item -> name.equals(item.getMaterialName()))
                .findFirst()
                .orElseGet(() -> {
                    DispatchStockPointRespVO.Stock created = new DispatchStockPointRespVO.Stock();
                    created.setMaterialCode(name);
                    created.setMaterialName(name);
                    created.setQuantity(0);
                    created.setUnits(new ArrayList<>());
                    target.getStocks().add(created);
                    return created;
                });
        stock.setQuantity(stock.getQuantity() + quantity);
        DispatchStockPointRespVO.Unit unit = new DispatchStockPointRespVO.Unit();
        unit.setRecordId(record.getId());
        unit.setSource(source);
        unit.setQuantity(quantity);
        stock.getUnits().add(unit);
    }

    /**
     * 仓库物资挂在仓库点上。点的名字和位置写在物资的仓库点里，同一仓库的物资收成一行。
     * 仓库点的所属组织往上不是这起事件的公司时，不进入存放点。
     */
    private void addWarehouse(Map<String, DispatchStockPointRespVO> points, long companyId, Map<Long, String> levels,
                              EntityRespDTO record, String source, int quantity) {
        Object raw = field(record, "material_point");
        if (!(raw instanceof Map<?, ?> map)) {
            return;
        }
        String placeName = text(map.get("name"));
        Long orgId = FacilityOwningFieldCodes.extractId(map.get("organization_id"));
        Long stationCompany = companyAbove(orgId, levels);
        if (!StringUtils.hasText(placeName) || stationCompany == null || stationCompany != companyId) {
            return;
        }
        String key = "warehouse:" + placeName;
        DispatchStockPointRespVO point = points.get(key);
        if (point == null) {
            point = new DispatchStockPointRespVO();
            Object idRaw = map.get("id");
            int pointId = idRaw instanceof Number number ? number.intValue() : Math.floorMod(placeName.hashCode(), 100_000) + 800_000;
            point.setId(pointId);
            point.setName(placeName);
            point.setPlace("仓库");
            point.setLongitude(decimal(map.get("longitude")));
            point.setLatitude(decimal(map.get("latitude")));
            point.setStocks(new ArrayList<>());
            points.put(key, point);
        }
        DispatchStockPointRespVO target = point;
        String name = StringUtils.hasText(RecordFields.name(record)) ? RecordFields.name(record) : "未命名物资";
        DispatchStockPointRespVO.Stock stock = target.getStocks().stream()
                .filter(item -> name.equals(item.getMaterialName()))
                .findFirst()
                .orElseGet(() -> {
                    DispatchStockPointRespVO.Stock created = new DispatchStockPointRespVO.Stock();
                    created.setMaterialCode(name);
                    created.setMaterialName(name);
                    created.setQuantity(0);
                    created.setUnits(new ArrayList<>());
                    target.getStocks().add(created);
                    return created;
                });
        stock.setQuantity(stock.getQuantity() + quantity);
        DispatchStockPointRespVO.Unit unit = new DispatchStockPointRespVO.Unit();
        unit.setRecordId(record.getId());
        unit.setSource(source);
        unit.setQuantity(quantity);
        stock.getUnits().add(unit);
    }

    private MaterialLedgerRowRespVO equipmentRow(EntityRespDTO equipment) {
        MaterialLedgerRowRespVO row = new MaterialLedgerRowRespVO();
        row.setRecordId(equipment.getId());
        row.setSource(MaterialDispatchRules.SOURCE_EQUIPMENT);
        row.setName(StringUtils.hasText(RecordFields.name(equipment)) ? RecordFields.name(equipment) : "未命名设备");
        row.setQuantity(1);
        row.setRescueMarked(MaterialDispatchRules.rescueMarked(field(equipment, EmergencyCommandFields.RESCUE_MATERIAL)));
        row.setOutbound(MaterialDispatchRules.alreadyOutbound(field(equipment, EmergencyCommandFields.RESCUE_OUTBOUND_EVENT)));
        return row;
    }

    private MaterialLedgerRowRespVO resourceRow(EntityRespDTO resource) {
        MaterialLedgerRowRespVO row = new MaterialLedgerRowRespVO();
        row.setRecordId(resource.getId());
        row.setSource(MaterialDispatchRules.SOURCE_RESOURCE);
        row.setName(StringUtils.hasText(RecordFields.name(resource)) ? RecordFields.name(resource) : "未命名物资");
        row.setQuantity(integer(field(resource, EmergencyCommandFields.RESOURCE_AVAILABLE)));
        row.setRescueMarked(false);
        row.setOutbound(false);
        return row;
    }

    private JSONArray keepConfirmed(JSONArray stored, JSONArray incoming) {
        JSONArray next = new JSONArray();
        if (stored != null) {
            for (int i = 0; i < stored.size(); i++) {
                JSONObject order = stored.getJSONObject(i);
                if (order != null && order.getBooleanValue("confirmed")) {
                    next.add(order);
                }
            }
        }
        for (int i = 0; i < incoming.size(); i++) {
            JSONObject order = incoming.getJSONObject(i);
            if (order == null || order.getBooleanValue("confirmed")) {
                continue;
            }
            boolean replaced = false;
            for (int kept = 0; kept < next.size(); kept++) {
                if (next.getJSONObject(kept).getLongValue("pointId") == order.getLongValue("pointId")) {
                    replaced = true;
                    break;
                }
            }
            if (!replaced) {
                order.put("confirmed", false);
                next.add(order);
            }
        }
        return next;
    }

    private EntityRespDTO requireEvent(String eventId) {
        long id = parseId(eventId, "事件不存在");
        records.assertVisible(EmergencyCommandFields.EVENT_CATALOG, id);
        EntityRespDTO event = records.get(id, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            throw new ServiceException(404, "事件不存在");
        }
        return event;
    }

    /**
     * 响应中和后期处置都能保存、确认调拨。进入后期处置不取消响应里原来能做的调拨。
     * 预警、待研判、结案不能写。
     */
    private EntityRespDTO requireResponding(String eventId) {
        EntityRespDTO event = requireEvent(eventId);
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        if (!EmergencyCommandFields.STATUS_RESPONDING.equals(status)
                && !EmergencyCommandFields.STATUS_AFTERMATH.equals(status)) {
            throw new ServiceException(400, "事件还不是响应中");
        }
        return event;
    }

    private EntityRespDTO require(Long recordId, String catalog, String missing) {
        if (recordId == null) {
            throw new ServiceException(400, missing);
        }
        EntityRespDTO record = records.get(recordId, catalog);
        if (record == null) {
            throw new ServiceException(400, missing);
        }
        return record;
    }

    private static JSONArray asArray(Object raw) {
        if (raw instanceof JSONArray array) {
            return array;
        }
        if (raw instanceof String text && StringUtils.hasText(text)) {
            return JSONArray.parseArray(text);
        }
        if (raw instanceof List<?> list) {
            return new JSONArray(list);
        }
        return null;
    }

    /**
     * 这起事件的公司。有场站时只认场站的所属组织。没有场站时认管线上已经写下的所属组织。
     * 再往上，机构层级里设成公司的那一家。走不到公司就空着，不用集团顶上。
     */
    private Long eventCompanyId(EntityRespDTO event, Map<Long, String> levels) {
        Long facilityId = FacilityOwningFieldCodes.extractId(field(event, FacilityOwningFieldCodes.FIELD_CODE));
        if (facilityId != null) {
            EntityRespDTO facility = records.get(facilityId, FACILITY);
            Long orgId = facility == null ? null : FacilityOwningFieldCodes.extractId(field(facility, "organization_id"));
            return companyAbove(orgId, levels);
        }
        Long pipelineId = FacilityOwningFieldCodes.extractId(field(event, EmergencyCommandFields.PIPELINE_SEGMENT));
        if (pipelineId == null) {
            return null;
        }
        EntityRespDTO pipeline = records.get(pipelineId, PIPELINE);
        Long orgId = pipeline == null ? null : FacilityOwningFieldCodes.extractId(field(pipeline, "organization_id"));
        return companyAbove(orgId, levels);
    }

    /** 从所属组织往上，第一家设成公司的节点。没设公司时返回空。 */
    private Long companyAbove(Long orgId, Map<Long, String> levels) {
        for (int step = 0; step < ORG_WALK_LIMIT && orgId != null; step++) {
            if (EmergencyOrgLevels.COMPANY.equals(EmergencyOrgLevels.canonical(levels.get(orgId)))) {
                return orgId;
            }
            EntityRespDTO org = records.get(orgId, ORGANIZATION);
            if (org == null || org.getId() == null) {
                return null;
            }
            orgId = FacilityOwningFieldCodes.extractId(field(org, "parentId"));
        }
        return null;
    }

    /** 清单里每一件都要落在这家公司的场站上。有一件不是，整批拒绝，原记录不变。 */
    private void assertInCompany(JSONArray plan, long companyId, Map<Long, String> levels) {
        Map<Long, Long> companyByFacility = new LinkedHashMap<>();
        for (int i = 0; i < plan.size(); i++) {
            JSONObject order = plan.getJSONObject(i);
            if (order == null || order.getBooleanValue("confirmed")) {
                continue;
            }
            JSONArray lines = order.getJSONArray("lines");
            if (lines == null) {
                continue;
            }
            for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
                JSONObject line = lines.getJSONObject(lineIndex);
                if (line == null) {
                    continue;
                }
                JSONArray units = line.getJSONArray("units");
                if (units == null) {
                    continue;
                }
                for (int unitIndex = 0; unitIndex < units.size(); unitIndex++) {
                    JSONObject unit = units.getJSONObject(unitIndex);
                    if (unit == null || unit.getIntValue("quantity") <= 0) {
                        continue;
                    }
                    String source = unit.getString("source");
                    String catalog = MaterialDispatchRules.SOURCE_EQUIPMENT.equals(source)
                            ? EmergencyCommandFields.EQUIPMENT_CATALOG
                            : EmergencyCommandFields.RESOURCE_CATALOG;
                    EntityRespDTO record = records.get(unit.getLongValue("recordId"), catalog);
                    if (record != null && EmergencyCommandFields.STORAGE_WAREHOUSE.equals(
                            text(field(record, EmergencyCommandFields.STORAGE_PLACE)))) {
                        Object point = field(record, "material_point");
                        Long orgId = point instanceof Map<?, ?> map
                                ? FacilityOwningFieldCodes.extractId(map.get("organization_id"))
                                : null;
                        Long warehouseCompany = companyAbove(orgId, levels);
                        if (warehouseCompany == null || warehouseCompany != companyId) {
                            throw new ServiceException(400, "这一处不在这家公司里");
                        }
                        continue;
                    }
                    Long facilityId = record == null
                            ? null
                            : FacilityOwningFieldCodes.extractId(field(record, FacilityOwningFieldCodes.FIELD_CODE));
                    Long stationCompany = facilityId == null ? null : companyByFacility.computeIfAbsent(facilityId, id -> {
                        EntityRespDTO station = records.get(id, FACILITY);
                        Long orgId = station == null
                                ? null
                                : FacilityOwningFieldCodes.extractId(field(station, "organization_id"));
                        return companyAbove(orgId, levels);
                    });
                    if (stationCompany == null || stationCompany != companyId) {
                        throw new ServiceException(400, "这一处不在这家公司里");
                    }
                }
            }
        }
    }

    /** 场站位置只读场站自己的经纬度。不读物资上的坐标。 */
    private static Double facilityCoordinate(EntityRespDTO facility, String axis) {
        if (facility == null || facility.getBaseFields() == null) {
            return null;
        }
        Double direct = decimal(facility.getBaseFields().get(axis));
        if (direct != null) {
            return direct;
        }
        return coordinate(facility, axis);
    }

    private static Double decimal(Object raw) {
        if (raw instanceof Number number) {
            return number.doubleValue();
        }
        if (raw instanceof String text && StringUtils.hasText(text)) {
            try {
                return Double.valueOf(text.trim());
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    private static Double coordinate(EntityRespDTO record, String axis) {
        if (record == null) {
            return null;
        }
        Object point = field(record, EmergencyCommandFields.RESOURCE_COORDINATE);
        if (point instanceof Map<?, ?> map && map.get(axis) instanceof Number number) {
            return number.doubleValue();
        }
        Object direct = field(record, axis);
        if (direct instanceof Number number) {
            return number.doubleValue();
        }
        return null;
    }

    private static int integer(Object raw) {
        if (raw instanceof Number number) {
            return number.intValue();
        }
        if (raw instanceof String text && StringUtils.hasText(text)) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException ex) {
                return 0;
            }
        }
        return 0;
    }

    private static long parseId(String raw, String message) {
        if (raw == null || raw.isBlank()) {
            throw new ServiceException(400, message);
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (RuntimeException ex) {
            throw new ServiceException(400, message);
        }
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    /** 确认时按原记录读现存，并记下要通过的改动。同一件被重复点名时按累计数量拒绝。 */
    private final class StockMemory implements MaterialDispatchRules.StockLook {
        private final Map<Long, Integer> resourceLeft = new LinkedHashMap<>();
        private final List<Change> changes = new ArrayList<>();

        @Override
        public boolean equipmentMarked(long recordId) {
            EntityRespDTO equipment = records.get(recordId, EmergencyCommandFields.EQUIPMENT_CATALOG);
            return equipment != null && MaterialDispatchRules.rescueMarked(
                    field(equipment, EmergencyCommandFields.RESCUE_MATERIAL));
        }

        @Override
        public boolean equipmentOutbound(long recordId) {
            EntityRespDTO equipment = records.get(recordId, EmergencyCommandFields.EQUIPMENT_CATALOG);
            if (equipment != null && MaterialDispatchRules.alreadyOutbound(
                    field(equipment, EmergencyCommandFields.RESCUE_OUTBOUND_EVENT))) {
                return true;
            }
            for (Change change : changes) {
                if (MaterialDispatchRules.SOURCE_EQUIPMENT.equals(change.source) && change.recordId == recordId) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public int resourceAvailable(long recordId) {
            if (!resourceLeft.containsKey(recordId)) {
                EntityRespDTO resource = records.get(recordId, EmergencyCommandFields.RESOURCE_CATALOG);
                resourceLeft.put(recordId, resource == null
                        ? 0 : integer(field(resource, EmergencyCommandFields.RESOURCE_AVAILABLE)));
            }
            return resourceLeft.get(recordId);
        }

        @Override
        public void take(String source, long recordId, int quantity) {
            if (MaterialDispatchRules.SOURCE_RESOURCE.equals(source)) {
                int left = resourceAvailable(recordId) - quantity;
                resourceLeft.put(recordId, left);
                changes.removeIf(change -> change.recordId == recordId);
                changes.add(new Change(source, recordId, left));
                return;
            }
            changes.add(new Change(source, recordId, 0));
        }

        private record Change(String source, long recordId, int availableAfter) {
        }
    }
}
