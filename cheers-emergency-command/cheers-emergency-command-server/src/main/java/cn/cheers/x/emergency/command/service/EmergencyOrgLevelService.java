package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyOrgLevelRespVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 机构层级。
 *
 * 管什么：每个组织节点单独写成集团、公司或所属单位。接报、名单和配人都读这一份。
 * 不管什么：不改组织机构那条记录，不改型号名称。
 * 禁止：没设级别时按型号名称补上一级。
 */
@Service
public class EmergencyOrgLevelService {

    static final String CATALOG = "emergency_org_level";
    static final String MODEL = "MODEL-emergency-org-level";

    @Resource
    private DynamicRecordGateway records;

    /** 已经设过级别的节点。没设的不在里面。 */
    public List<EmergencyOrgLevelRespVO> list() {
        List<EmergencyOrgLevelRespVO> rows = new ArrayList<>();
        for (Map.Entry<Long, String> entry : byOrganization().entrySet()) {
            EmergencyOrgLevelRespVO row = new EmergencyOrgLevelRespVO();
            row.setOrganizationId(entry.getKey());
            row.setLevel(entry.getValue());
            rows.add(row);
        }
        return rows;
    }

    /** 组织节点编号到级别。只含已经设过的。 */
    public Map<Long, String> byOrganization() {
        Map<Long, String> levels = new LinkedHashMap<>();
        for (EntityRespDTO row : records.listAll(CATALOG)) {
            Long orgId = FacilityOwningFieldCodes.extractId(RecordFields.field(row, "organization_id"));
            String level = EmergencyOrgLevels.canonical(text(RecordFields.field(row, "org_level")));
            if (orgId != null && !level.isEmpty()) {
                levels.putIfAbsent(orgId, level);
            }
        }
        return levels;
    }

    /** 设这个节点的级别。级别空着就删掉这一行。 */
    public void save(Long organizationId, String level) {
        if (organizationId == null) {
            throw new ServiceException(400, "请选择组织节点");
        }
        String canonical = level == null || level.isBlank() ? "" : EmergencyOrgLevels.canonical(level);
        if (level != null && !level.isBlank() && canonical.isEmpty()) {
            throw new ServiceException(400, "级别只能是集团、公司或所属单位");
        }
        EntityRespDTO existing = find(organizationId);
        if (canonical.isEmpty()) {
            if (existing != null) {
                records.delete(existing.getId(), CATALOG);
            }
            return;
        }
        Map<String, Object> organization = new LinkedHashMap<>();
        organization.put("entityTypeCode", "organization");
        organization.put("id", organizationId);
        Map<String, Object> base = new LinkedHashMap<>();
        // 组织节点是引用字段。必须写成目录加编号。专用列只存编号。
        base.put("organization_id", organization);
        base.put("org_level", canonical);
        String name = "机构层级 " + organizationId;
        if (existing == null) {
            records.create(CATALOG, MODEL, name, Map.of(), base);
            return;
        }
        records.update(existing.getId(), CATALOG, name, Map.of(), base);
    }

    private EntityRespDTO find(Long organizationId) {
        for (EntityRespDTO row : records.listAll(CATALOG)) {
            Long orgId = FacilityOwningFieldCodes.extractId(RecordFields.field(row, "organization_id"));
            if (organizationId.equals(orgId)) {
                return row;
            }
        }
        return null;
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
