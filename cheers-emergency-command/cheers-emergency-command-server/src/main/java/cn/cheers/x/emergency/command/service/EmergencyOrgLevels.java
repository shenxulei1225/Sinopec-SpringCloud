package cn.cheers.x.emergency.command.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 机构层级的三个字。
 *
 * 管什么：把用户设的级别，以及预案框上原来写的省公司、所属公司，收成集团、公司、所属单位。
 * 不管什么：不看组织节点的型号名称。名称是用户起的。
 * 禁止：没有配置时按上级型号补一级。
 */
public final class EmergencyOrgLevels {

    public static final String GROUP = "集团";
    public static final String COMPANY = "公司";
    public static final String UNIT = "所属单位";

    private EmergencyOrgLevels() {
    }

    /** 集团、公司、所属单位原样留下。预案框上的省公司按公司读，所属公司按所属单位读。别的字都是空。 */
    public static String canonical(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (GROUP.equals(text)) {
            return GROUP;
        }
        if (COMPANY.equals(text) || "省公司".equals(text)) {
            return COMPANY;
        }
        if (UNIT.equals(text) || "所属公司".equals(text)) {
            return UNIT;
        }
        return "";
    }

    /**
     * 从近到远走过的节点。每一级只留更近的那一家。
     * 没设级别的节点跳过。
     */
    public static Map<String, Long> nearest(List<Mark> upward) {
        Map<String, Long> found = new LinkedHashMap<>();
        if (upward == null) {
            return found;
        }
        for (Mark mark : upward) {
            if (mark == null) {
                continue;
            }
            String level = canonical(mark.level());
            if (!level.isEmpty()) {
                found.putIfAbsent(level, mark.id());
            }
        }
        return found;
    }

    /** 一个组织节点和用户给它设的级别。级别空着表示没设。 */
    public record Mark(long id, String level) {
    }
}
