package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.PostUnitDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 应急事件名单和打开详情时，判断登录人能不能看见。
 *
 * 管什么：任职挂在集团、公司或所属单位上，就看见这一支下面的事件。
 * 事件的所属单位从场站或管线自己的所属组织往上读。场站事件只看场站，不看它连接的管线。
 * 不管什么：不读人员另存的数据范围。不按场站开通收窄。其它目录仍走原来的范围。
 * 禁止：用组织节点的自定名称当级别。名称可能是作业区、项目部。
 */
@Component
public class EmergencyEventAccess {

    private static final String ORGANIZATION = "organization";
    private static final String FACILITY = "facility";
    private static final String PIPELINE = "pipeline";

    @Resource
    private DynamicRecordGateway records;
    @Resource
    private EmergencyOrgLevelService orgLevels;

    /** 登录人任职覆盖到的应急事件。状态和类型按传入的字再筛。 */
    public List<EntityRespDTO> listVisible(String eventStatus, String eventType) {
        OrgIndex index = index();
        List<EntityRespDTO> matched = new ArrayList<>();
        for (EntityRespDTO event : records.listAll(EmergencyCommandFields.EVENT_CATALOG)) {
            if (event == null || event.getId() == null) {
                continue;
            }
            if (!matches(event, EmergencyCommandFields.EVENT_STATUS, eventStatus)) {
                continue;
            }
            if (!matches(event, EmergencyCommandFields.EVENT_TYPE, eventType)) {
                continue;
            }
            if (visible(event, index)) {
                matched.add(event);
            }
        }
        matched.sort(Comparator.comparing(EntityRespDTO::getId).reversed());
        return matched;
    }

    /** 看不到时 403。事件不存在时 404。 */
    public void assertCanSee(Long id) {
        EntityRespDTO event = records.get(id, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            throw new ServiceException(404, "应急事件不存在");
        }
        if (!visible(event, index())) {
            throw new ServiceException(403, "这起事件不在你的职务范围内");
        }
    }

    private boolean visible(EntityRespDTO event, OrgIndex index) {
        Long facilityId = FacilityOwningFieldCodes.extractId(
                RecordFields.field(event, EmergencyCommandFields.FACILITY));
        Long pipelineId = FacilityOwningFieldCodes.extractId(
                RecordFields.field(event, EmergencyCommandFields.PIPELINE_SEGMENT));
        Long sourceId = facilityId != null ? facilityId : pipelineId;
        String catalog = facilityId != null ? FACILITY : PIPELINE;
        if (sourceId == null) {
            return false;
        }
        EntityRespDTO source = records.get(sourceId, catalog);
        if (source == null) {
            return false;
        }
        Long orgId = FacilityOwningFieldCodes.extractId(RecordFields.field(source, "organization_id"));
        Long anchor = anchorOf(orgId, index.nodes, index.levels);
        return anchor != null && index.covered.contains(anchor);
    }

    /** 从所属组织往上。先所属单位，再公司，再集团。级别来自机构层级，不看型号名称。 */
    private static Long anchorOf(Long orgId, Map<Long, OrgNode> nodes, Map<Long, String> levels) {
        Long unitId = null;
        Long companyId = null;
        Long groupId = null;
        Set<Long> seen = new HashSet<>();
        for (int step = 0; step < 8 && orgId != null && seen.add(orgId); step++) {
            OrgNode node = nodes.get(orgId);
            if (node == null) {
                break;
            }
            String tier = EmergencyOrgLevels.canonical(levels.get(node.id));
            if (EmergencyOrgLevels.UNIT.equals(tier) && unitId == null) {
                unitId = node.id;
            } else if (EmergencyOrgLevels.COMPANY.equals(tier) && companyId == null) {
                companyId = node.id;
            } else if (EmergencyOrgLevels.GROUP.equals(tier) && groupId == null) {
                groupId = node.id;
            }
            orgId = node.parentId;
        }
        return EmergencyUnitAnchor.choose(unitId, companyId, groupId);
    }

    private OrgIndex index() {
        Map<Long, OrgNode> nodes = new HashMap<>();
        Map<Long, List<Long>> children = new HashMap<>();
        for (EntityRespDTO org : records.listAll(ORGANIZATION)) {
            if (org == null || org.getId() == null) {
                continue;
            }
            Long parentId = FacilityOwningFieldCodes.extractId(RecordFields.field(org, "parentId"));
            nodes.put(org.getId(), new OrgNode(org.getId(), parentId));
            if (parentId != null) {
                children.computeIfAbsent(parentId, key -> new ArrayList<>()).add(org.getId());
            }
        }
        Set<Long> covered = new HashSet<>();
        Map<Long, String> levels = orgLevels.byOrganization();
        for (PostUnitDTO post : records.myPostUnits()) {
            if (post.getUnitId() == null || !ORGANIZATION.equals(post.getRegistryCode())) {
                continue;
            }
            cover(post.getUnitId(), children, covered);
        }
        return new OrgIndex(nodes, covered, levels);
    }

    private static void cover(Long id, Map<Long, List<Long>> children, Set<Long> covered) {
        List<Long> pending = new ArrayList<>();
        pending.add(id);
        for (int index = 0; index < pending.size(); index++) {
            Long current = pending.get(index);
            if (current == null || !covered.add(current)) {
                continue;
            }
            List<Long> next = children.get(current);
            if (next != null) {
                pending.addAll(next);
            }
        }
    }

    private static boolean matches(EntityRespDTO event, String field, String expected) {
        if (expected == null || expected.isBlank()) {
            return true;
        }
        Object raw = RecordFields.field(event, field);
        return expected.trim().equals(raw == null ? "" : String.valueOf(raw).trim());
    }

    private record OrgNode(Long id, Long parentId) {
    }

    private record OrgIndex(Map<Long, OrgNode> nodes, Set<Long> covered, Map<Long, String> levels) {
    }
}
