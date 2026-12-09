package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyOwningUnitRespVO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 从接报选中的管线段或场站读出所属单位。
 *
 * 管什么：管线用它已经写下的所属组织。场站用场站自己的所属组织。再往上，机构层级里设成所属单位的那一家是所属单位。
 * 不管什么：不把所属单位再写到事件上。事件仍只存管线或场站。
 * 禁止：用场站连接的管线再算一家单位。两栏同时传来时只认场站。所属组织空着时编一个单位。
 */
@Component
public class OwningUnitResolver {

    private static final String PIPELINE = "pipeline";
    private static final String FACILITY = "facility";
    private static final String ORGANIZATION = "organization";

    @Resource
    private DynamicRecordGateway records;
    @Resource
    private EmergencyOrgLevelService orgLevels;

    /** 两栏都没选时，说明是空的。选了但关系没写上，说明里写出定不出所属单位。 */
    public EmergencyOwningUnitRespVO resolve(Long pipelineSegmentId, Long facilityId) {
        if (facilityId != null) {
            pipelineSegmentId = null;
        }
        Map<Long, String> levels = orgLevels.byOrganization();
        Hit segment = hit(pipelineSegmentId, PIPELINE, "这条管线段", levels);
        Hit facility = hit(facilityId, FACILITY, "这座场站", levels);
        EmergencyOwningUnitRespVO view = new EmergencyOwningUnitRespVO();
        view.setNote(OwningUnitTexts.explain(segment.name, segment.gap, facility.name, facility.gap));
        if (segment.name != null && (facilityId == null || segment.name.equals(facility.name))) {
            view.setUnitId(segment.id);
            view.setUnitName(segment.name);
        } else if (pipelineSegmentId == null && facility.name != null) {
            view.setUnitId(facility.id);
            view.setUnitName(facility.name);
        }
        return view;
    }

    private Hit hit(Long id, String catalog, String label, Map<Long, String> levels) {
        if (id == null) {
            return Hit.none();
        }
        EntityRespDTO row = records.get(id, catalog);
        if (row == null) {
            return Hit.gap(label + "不存在。");
        }
        Long orgId = FacilityOwningFieldCodes.extractId(RecordFields.field(row, "organization_id"));
        if (orgId == null) {
            return Hit.gap(label + "还没有所属组织，定不出所属单位。");
        }
        Hit found = walk(orgId, levels);
        if (found.name == null) {
            return Hit.gap(label + "的所属组织往上，没有直接挂在公司下面的单位。");
        }
        return found;
    }

    /** 从写下的所属组织往上。更近的、设成所属单位的那一家优先。没设级别的跳过。 */
    private Hit walk(Long orgId, Map<Long, String> levels) {
        Hit found = Hit.none();
        for (int step = 0; step < 8 && orgId != null; step++) {
            EntityRespDTO org = records.get(orgId, ORGANIZATION);
            if (org == null || org.getId() == null) {
                break;
            }
            if (EmergencyOrgLevels.UNIT.equals(EmergencyOrgLevels.canonical(levels.get(org.getId())))
                    && found.name == null) {
                String title = RecordFields.name(org);
                found = new Hit(String.valueOf(org.getId()), title == null ? "" : title.trim(), null);
            }
            orgId = FacilityOwningFieldCodes.extractId(RecordFields.field(org, "parentId"));
        }
        return found;
    }

    private record Hit(String id, String name, String gap) {
        static Hit none() {
            return new Hit(null, null, null);
        }

        static Hit gap(String gap) {
            return new Hit(null, null, gap);
        }
    }
}
