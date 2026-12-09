package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyResourceGapRespVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.OwnershipDeclarationDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityCategoryMembershipDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.cheers.x.emergency.command.service.RecordFields.field;

/**
 * 指挥页右上角「预案资源对照」：这起事件应该有哪些资源、所属场站里有多少、缺多少。
 *
 * 管什么：
 * - 应有：事件研判时选定的预案上，资源要求每一行的数量。
 * - 现有：事件所属场站里的站内应急资源中，归在这个资源类型或它下级分类里的记录，可用数量相加。
 *   没填可用数量的记录不计入，单独数件数。单位不换算。
 * - 缺口：应有减现有，不缺时为 0。
 * - 所属场站只认两本目录在数据管理方式里声明的、指向场站目录的那一栏。
 *
 * 不管什么：不写任何数据。不判断资源放在哪个仓库。
 * 禁止：读不到预案、所属场站或分类时拿别的字段顶上，或按名称猜资源类型。缺什么就在 notice 里说缺什么。
 */
@Service
public class EmergencyResourceGapQueryService {

    @Resource
    private DynamicRecordGateway records;

    /**
     * @param eventId 应急事件编号；登录人看不到这起事件时 403
     * @return 逐行对照。还没选预案、预案没写资源要求时 rows 为空，notice 说明原因。
     *         读不到所属场站时 rows 只有应有，现有和缺口为空，notice 说明缺哪一项。
     */
    public EmergencyResourceGapRespVO compare(String eventId) {
        Long id = parseId(eventId);
        records.assertVisible(EmergencyCommandFields.EVENT_CATALOG, id);
        EntityRespDTO event = records.get(id, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            throw new ServiceException(404, "应急事件不存在");
        }
        EmergencyResourceGapRespVO resp = new EmergencyResourceGapRespVO();
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        if (planId.isEmpty()) {
            resp.setNotice("研判选定预案后列出");
            return resp;
        }
        resp.setPlanId(planId);
        EntityRespDTO plan = records.get(parseId(planId), EmergencyCommandFields.PLAN_CATALOG);
        if (plan == null) {
            resp.setNotice("这起事件选定的预案已不存在");
            return resp;
        }
        resp.setPlanName(RecordFields.name(plan));
        JSONArray requirements = EmergencyCommandRecords.read(field(plan, EmergencyCommandFields.RESOURCE_REQUIREMENTS));
        if (requirements.isEmpty()) {
            resp.setNotice("这份预案还没写资源要求");
            return resp;
        }
        EntityCategoryMembershipDTO membership = records.categoryMembership(EmergencyCommandFields.RESOURCE_CATALOG);
        FacilityScope scope = resolveFacility(event);
        resp.setFacilityId(scope.facilityId());
        resp.setNotice(scope.notice());
        List<EntityRespDTO> stock = scope.notice() == null
                ? facilityStock(scope.facilityId(), scope.resourceField()) : null;
        resp.setRows(compareRows(requirements, membership, stock));
        return resp;
    }

    /**
     * 逐行算应有、现有、缺口。
     *
     * @param stock 所属场站里的站内应急资源；为 null 表示读不到所属场站，只填应有
     */
    static List<EmergencyResourceGapRespVO.Row> compareRows(
            JSONArray requirements, EntityCategoryMembershipDTO membership, List<EntityRespDTO> stock) {
        Map<Long, String> names = new HashMap<>();
        Map<Long, List<Long>> children = new HashMap<>();
        for (EntityCategoryMembershipDTO.Node node : membership.getCategories()) {
            names.put(node.getId(), node.getName());
            children.computeIfAbsent(node.getParentId(), k -> new ArrayList<>()).add(node.getId());
        }
        List<EmergencyResourceGapRespVO.Row> rows = new ArrayList<>();
        for (int i = 0; i < requirements.size(); i++) {
            JSONObject item = requirements.getJSONObject(i);
            EmergencyResourceGapRespVO.Row row = new EmergencyResourceGapRespVO.Row();
            row.setCategoryId(item == null ? null : FacilityOwningFieldCodes.extractId(item.get("categoryId")));
            row.setRequired(item == null ? null : number(item.get("quantity")));
            row.setUnit(item == null ? null : StringUtils.trimWhitespace(item.getString("unit")));
            rows.add(row);
            if (row.getCategoryId() == null || !names.containsKey(row.getCategoryId())) {
                row.setNotice("资源类型不存在");
                continue;
            }
            row.setCategoryName(names.get(row.getCategoryId()));
            if (stock == null) {
                continue;
            }
            Set<Long> covered = descendants(row.getCategoryId(), children);
            double existing = 0;
            int unfilled = 0;
            for (EntityRespDTO resource : stock) {
                if (!belongs(membership.getCategoryIdsByEntity().get(resource.getId()), covered)) {
                    continue;
                }
                Double available = number(field(resource, EmergencyCommandFields.RESOURCE_AVAILABLE));
                if (available == null) {
                    unfilled++;
                } else {
                    existing += available;
                }
            }
            row.setExisting(existing);
            row.setUnfilledCount(unfilled);
            row.setGap(row.getRequired() == null ? null : Math.max(0, row.getRequired() - existing));
        }
        return rows;
    }

    private record FacilityScope(Long facilityId, String resourceField, String notice) {
    }

    /** 两本目录各自指向场站目录的归属栏，再读事件上这一栏的值。缺哪一项就在 notice 里说哪一项。 */
    private FacilityScope resolveFacility(EntityRespDTO event) {
        OwnershipDeclarationDTO eventField = facilityDeclaration(EmergencyCommandFields.EVENT_CATALOG);
        if (eventField == null) {
            return new FacilityScope(null, null, "应急事件目录还没有在数据管理方式里按场站声明归属，算不出现有");
        }
        OwnershipDeclarationDTO resourceField = facilityDeclaration(EmergencyCommandFields.RESOURCE_CATALOG);
        if (resourceField == null) {
            return new FacilityScope(null, null, "站内应急资源目录还没有在数据管理方式里按场站声明归属，算不出现有");
        }
        Long facilityId = FacilityOwningFieldCodes.extractId(field(event, eventField.getFieldCode().trim()));
        if (facilityId == null) {
            return new FacilityScope(null, null, "这起事件还没填" + eventField.getFieldName() + "，算不出现有");
        }
        return new FacilityScope(facilityId, resourceField.getFieldCode().trim(), null);
    }

    private OwnershipDeclarationDTO facilityDeclaration(String catalog) {
        for (OwnershipDeclarationDTO view : records.ownershipDeclarations(catalog)) {
            if (FacilityOwningFieldCodes.TARGET_ENTITY_TYPE.equals(view.getTargetRegistryCode())
                    && StringUtils.hasText(view.getFieldCode())) {
                return view;
            }
        }
        return null;
    }

    private List<EntityRespDTO> facilityStock(Long facilityId, String resourceField) {
        List<EntityRespDTO> stock = new ArrayList<>();
        for (EntityRespDTO resource : records.listAll(EmergencyCommandFields.RESOURCE_CATALOG)) {
            if (facilityId.equals(FacilityOwningFieldCodes.extractId(field(resource, resourceField)))) {
                stock.add(resource);
            }
        }
        return stock;
    }

    private static Set<Long> descendants(Long root, Map<Long, List<Long>> children) {
        Set<Long> out = new HashSet<>();
        List<Long> pending = new ArrayList<>(List.of(root));
        while (!pending.isEmpty()) {
            Long current = pending.remove(pending.size() - 1);
            if (out.add(current)) {
                pending.addAll(children.getOrDefault(current, List.of()));
            }
        }
        return out;
    }

    private static boolean belongs(List<Long> categoryIds, Set<Long> covered) {
        if (categoryIds == null) {
            return false;
        }
        for (Long categoryId : categoryIds) {
            if (covered.contains(categoryId)) {
                return true;
            }
        }
        return false;
    }

    private static Long parseId(String raw) {
        try {
            return Long.valueOf(raw.trim());
        } catch (RuntimeException ex) {
            throw new ServiceException(400, "编号不正确");
        }
    }

    private static String text(Object raw) {
        if (raw instanceof Map<?, ?> ref) {
            return text(ref.get("id"));
        }
        return raw == null ? "" : String.valueOf(raw).trim();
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
