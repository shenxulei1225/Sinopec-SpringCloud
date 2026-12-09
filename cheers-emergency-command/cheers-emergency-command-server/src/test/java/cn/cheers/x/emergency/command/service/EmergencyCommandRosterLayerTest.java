package cn.cheers.x.emergency.command.service;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmergencyCommandRosterLayerTest {

    @Test
    void childUsesItsOwnTier() {
        EmergencyCommandOrg.Group company = group("company", "公司网络与信息系统安全突发事件应急领导小组", "group", "省公司");
        EmergencyCommandOrg.Group group = group("group", "集团公司网络与信息系统安全突发事件应急领导小组", "", "集团");
        Map<String, EmergencyCommandOrg.Group> byId = Map.of(company.id(), company, group.id(), group);
        assertEquals("公司", EmergencyCommandRosterService.tierOf(company, byId));
        assertEquals("集团", EmergencyCommandRosterService.tierOf(group, byId));
    }

    @Test
    void childWithoutTierInheritsParent() {
        EmergencyCommandOrg.Group unit = group("unit", "所属单位应急领导小组", "company", "所属公司");
        EmergencyCommandOrg.Group child = group("child", "质量安全环保部", "unit", "");
        EmergencyCommandOrg.Group company = group("company", "公司应急领导小组", "", "省公司");
        Map<String, EmergencyCommandOrg.Group> byId = Map.of(unit.id(), unit, child.id(), child, company.id(), company);
        assertEquals("所属单位", EmergencyCommandRosterService.tierOf(child, byId));
    }

    @Test
    void nearestConfiguredLevelIgnoresTheNodeName() {
        Map<String, Long> found = EmergencyOrgLevels.nearest(List.of(
                new EmergencyOrgLevels.Mark(86L, "所属单位"),
                new EmergencyOrgLevels.Mark(82L, "公司"),
                new EmergencyOrgLevels.Mark(68L, "集团")
        ));
        assertEquals(86L, found.get("所属单位"));
        assertEquals(82L, found.get("公司"));
        assertEquals(68L, found.get("集团"));
        assertEquals("", EmergencyOrgLevels.canonical("作业区"));
    }

    @Test
    void fieldGroupUsesTheLevelWrittenOnTheBox() {
        EmergencyCommandOrg.Group field = group("field", "现场工作组", "company", "所属公司");
        EmergencyCommandOrg.Group company = group("company", "公司应急领导小组", "", "省公司");
        EmergencyCommandOrg.Group team = group("team", "应急救援队伍", "field", "");
        Map<String, EmergencyCommandOrg.Group> byId = Map.of(field.id(), field, company.id(), company, team.id(), team);
        assertEquals("所属单位", EmergencyCommandRosterService.tierOf(field, byId));
        assertEquals("所属单位", EmergencyCommandRosterService.tierOf(team, byId));
    }

    @Test
    void fieldGroupWithoutALevelStaysWithTheCompany() {
        EmergencyCommandOrg.Group field = group("field", "现场工作组", "company", "");
        EmergencyCommandOrg.Group company = group("company", "公司应急领导小组", "", "省公司");
        EmergencyCommandOrg.Group team = group("team", "应急救援队伍", "field", "");
        Map<String, EmergencyCommandOrg.Group> byId = Map.of(field.id(), field, company.id(), company, team.id(), team);
        assertEquals("公司", EmergencyCommandRosterService.tierOf(field, byId));
        assertEquals("公司", EmergencyCommandRosterService.tierOf(team, byId));
    }

    @Test
    void missingTierStaysEmpty() {
        EmergencyCommandOrg.Group company = group("company", "公司应急领导小组", "", "");
        Map<String, EmergencyCommandOrg.Group> byId = Map.of(company.id(), company);
        assertEquals("", EmergencyCommandRosterService.tierOf(company, byId));
    }

    private static EmergencyCommandOrg.Group group(String id, String name, String parentId, String orgTier) {
        return new EmergencyCommandOrg.Group(id, name, "", parentId, "down", "", List.of(), List.of(), "", List.of(), null, orgTier);
    }
}
