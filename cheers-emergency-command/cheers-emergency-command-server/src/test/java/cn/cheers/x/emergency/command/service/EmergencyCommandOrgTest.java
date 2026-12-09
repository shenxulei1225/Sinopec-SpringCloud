package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgSeatRespVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmergencyCommandOrgTest {

    private static final String TEMPLATE = "{\"levels\":["
            + "{\"level\":\"I\",\"groups\":[{\"name\":\"现场应急指挥部\",\"seats\":["
            + "{\"role\":\"总指挥\",\"postName\":\"事发单位主要负责人\"},{\"role\":\"\",\"postName\":\"漏写席位\"}]}]},"
            + "{\"level\":\"II\",\"groups\":[{\"name\":\"现场应急指挥部\"},{\"name\":\"现场工作组\"}]}]}";

    @Test
    void unitLeadershipListsConfiguredManagers() {
        List<EmergencyCommandRosterService.UnitManagerPost> posts = List.of(
                new EmergencyCommandRosterService.UnitManagerPost("办公室（党委办公室）", "办公室经理", List.of(5463L)),
                new EmergencyCommandRosterService.UnitManagerPost("财务部", "财务部经理", List.of()));
        List<EmergencyCommandOrgSeatRespVO> seats = EmergencyCommandOrgService.unitLeadershipSeats(posts, Map.of(5463L, "张三"));
        assertEquals(2, seats.size());
        assertEquals("成员", seats.get(0).getRole());
        assertEquals("办公室经理", seats.get(0).getPostName());
        assertEquals("张三", seats.get(0).getPersons().get(0).getName());
        assertTrue(seats.get(1).getPersons().isEmpty());
    }

    @Test
    void snapshotCopiesSeatsWithoutPeople() {
        List<EmergencyCommandOrg.Group> groups = EmergencyCommandOrg.parseTemplate(TEMPLATE);
        assertEquals(3, groups.size());
        assertEquals(List.of(new EmergencyCommandOrg.Seat("总指挥", "事发单位主要负责人")), groups.get(0).seats());
        JSONObject seat = EmergencyCommandOrg.snapshot(groups).getJSONArray("groups").getJSONObject(0)
                .getJSONArray("seats").getJSONObject(0);
        assertTrue(seat.getJSONArray("personIds").isEmpty());
    }

    @Test
    void companyLeadershipLeaderComesOnlyFromThatSeat() {
        String raw = "{\"levels\":[{\"level\":\"II\",\"groups\":["
                + "{\"name\":\"所属单位应急领导小组\",\"seats\":[{\"role\":\"组长\",\"postName\":\"主要负责人\"}]},"
                + "{\"name\":\"公司应急领导小组\",\"seats\":[{\"role\":\"副组长\",\"postName\":\"分管领导\"},{\"role\":\"组长\",\"postName\":\"主要负责人\"}]}"
                + "]}]}";
        JSONObject snapshot = EmergencyCommandOrg.snapshot(EmergencyCommandOrg.parseTemplate(raw));
        assertNull(EmergencyCommandOrg.companyLeadershipLeaderId(snapshot, "II"));
        JSONObject filled = EmergencyCommandOrg.assign(snapshot, 1, 1, List.of(88L));
        assertEquals(88L, EmergencyCommandOrg.companyLeadershipLeaderId(filled, "II"));
        assertNull(EmergencyCommandOrg.companyLeadershipLeaderId(filled, "I"));
        JSONObject otherGroup = EmergencyCommandOrg.assign(snapshot, 0, 0, List.of(9L));
        assertNull(EmergencyCommandOrg.companyLeadershipLeaderId(otherGroup, "II"));
        assertEquals(List.of("所属单位应急领导小组", "公司应急领导小组"),
                EmergencyCommandOrg.orderGroupNames(filled, "II"));
        assertEquals(1, EmergencyCommandOrg.orderSeats(filled, "II").size());
        assertEquals(88L, EmergencyCommandOrg.orderSeats(filled, "II").get(0).personId());
        assertEquals("组长", EmergencyCommandOrg.orderSeats(filled, "II").get(0).role());
    }

    @Test
    void eachLevelShowsOnlyItsOwnGroups() {
        JSONObject snapshot = EmergencyCommandOrg.snapshot(EmergencyCommandOrg.parseTemplate(TEMPLATE));
        assertEquals(List.of(0), EmergencyCommandOrg.visibleGroupIndexes(snapshot, "I"));
        assertEquals(List.of(1, 2), EmergencyCommandOrg.visibleGroupIndexes(snapshot, "II"));
        assertEquals(List.of(), EmergencyCommandOrg.visibleGroupIndexes(snapshot, "III"));
        assertNull(EmergencyCommandOrg.visibleGroupIndexes(null, "I"));
    }

    @Test
    void assignReplacesOnlyThatSeatAndShowsNames() {
        JSONObject snapshot = EmergencyCommandOrg.snapshot(EmergencyCommandOrg.parseTemplate(TEMPLATE));
        JSONObject next = EmergencyCommandOrg.assign(snapshot, 0, 0, List.of(937L, 404L, 937L));
        assertTrue(snapshot.getJSONArray("groups").getJSONObject(0).getJSONArray("seats")
                .getJSONObject(0).getJSONArray("personIds").isEmpty());
        assertEquals(Set.of(937L, 404L), EmergencyCommandOrg.personIds(next, "I"));
        EmergencyCommandOrg.Shown shown = EmergencyCommandOrg.show(next, "I", Map.of(937L, "赵文博"));
        var persons = shown.groups().get(0).getSeats().get(0).getPersons();
        assertEquals("赵文博", persons.get(0).getName());
        assertEquals(EmergencyCommandOrg.MISSING_PERSON, persons.get(1).getName());
        assertThrows(ServiceException.class, () -> EmergencyCommandOrg.assign(snapshot, 0, 5, List.of()));
        assertThrows(ServiceException.class, () -> EmergencyCommandOrg.assign(null, 0, 0, List.of()));
    }

    @Test
    void showExplainsWhyTheRosterIsEmpty() {
        assertEquals("这起事件还没有抄下指挥机构",
                EmergencyCommandOrg.show(null, "I", Map.of()).gap());
        EmergencyCommandOrg.Shown standing = EmergencyCommandOrg.standing(TEMPLATE, "");
        assertEquals("现场应急指挥部", standing.groups().get(0).getName());
        assertEquals("总指挥", standing.groups().get(0).getSeats().get(0).getRole());
        assertTrue(standing.groups().get(0).getSeats().get(0).getPersons() == null
                || standing.groups().get(0).getSeats().get(0).getPersons().isEmpty());
        assertEquals("现场应急指挥部", EmergencyCommandOrg.standing(TEMPLATE, "III").groups().get(0).getName());
        JSONObject empty = EmergencyCommandOrg.snapshot(List.of());
        assertEquals("这份预案还没有指挥机构", EmergencyCommandOrg.show(empty, "I", Map.of()).gap());
        JSONObject snapshot = EmergencyCommandOrg.snapshot(EmergencyCommandOrg.parseTemplate(TEMPLATE));
        assertEquals("这一级没有指挥组", EmergencyCommandOrg.show(snapshot, "III", Map.of()).gap());
        assertEquals(2, EmergencyCommandOrg.show(snapshot, "II", Map.of()).groups().size());
    }

    @Test
    void commandChartIsSharedAndFieldGroupStaysAtCompanyLevel() {
        String raw = "{\"levels\":["
                + "{\"level\":\"I\",\"groups\":["
                + "{\"id\":\"lead\",\"name\":\"公司应急领导小组\"},"
                + "{\"id\":\"field\",\"name\":\"现场工作组\"}"
                + "],\"links\":[{\"id\":\"l1\",\"sourceId\":\"lead\",\"targetId\":\"field\",\"kind\":\"lead\"}]},"
                + "{\"level\":\"III\",\"groups\":["
                + "{\"id\":\"lead3\",\"name\":\"另一套领导小组\"},"
                + "{\"id\":\"field3\",\"name\":\"现场工作组\"}"
                + "]}]}";
        var company = EmergencyCommandOrg.standing(raw, "II");
        assertEquals(List.of("公司应急领导小组", "现场工作组"),
                company.groups().stream().map(group -> group.getName()).toList());
        assertEquals(1, company.links().size());
        var lower = EmergencyCommandOrg.standing(raw, "III");
        assertEquals(List.of("公司应急领导小组"), lower.groups().stream().map(group -> group.getName()).toList());
        assertEquals(0, lower.links().size());
        JSONObject snapshot = EmergencyCommandOrg.snapshot(EmergencyCommandOrg.parseTemplate(raw));
        assertEquals(List.of(2), EmergencyCommandOrg.visibleGroupIndexes(snapshot, "III"));
        assertEquals(List.of(0, 1), EmergencyCommandOrg.visibleGroupIndexes(snapshot, "I"));
    }

    @Test
    void chartKeepsParentAndRightAttachment() {
        String raw = "{\"levels\":[{\"level\":\"II\",\"groups\":["
                + "{\"id\":\"a\",\"name\":\"应急领导小组\",\"seats\":[{\"role\":\"组长\",\"postName\":\"事发单位主要负责人\"}]},"
                + "{\"id\":\"b\",\"name\":\"领导小组办公室\",\"parentId\":\"a\",\"attach\":\"right\"},"
                + "{\"id\":\"c\",\"name\":\"现场工作组\",\"secondName\":\"所属单位应急领导小组\",\"parentId\":\"a\",\"attach\":\"down\"}"
                + "]}]}";
        JSONObject snapshot = EmergencyCommandOrg.snapshot(EmergencyCommandOrg.parseTemplate(raw));
        JSONObject office = snapshot.getJSONArray("groups").getJSONObject(1);
        assertEquals("a", office.getString("parentId"));
        assertEquals("right", office.getString("attach"));
        JSONObject field = snapshot.getJSONArray("groups").getJSONObject(2);
        assertEquals("down", field.getString("attach"));
        assertEquals("所属单位应急领导小组", field.getString("secondName"));
        assertEquals(null, field.getJSONObject("formation"));
        assertEquals("a", EmergencyCommandOrg.show(snapshot, "II", Map.of()).groups().get(1).getParentId());
    }

    @Test
    void fieldGroupKeepsWhyItIsFormed() {
        String raw = "{\"levels\":[{\"level\":\"II\",\"groups\":["
                + "{\"id\":\"field\",\"name\":\"现场工作组\",\"formation\":{"
                + "\"standing\":false,"
                + "\"mark\":\"非常设，II级启动后成立\","
                + "\"activate\":\"启动 II 级（公司级）后，由领导小组指令成立\","
                + "\"leader\":\"组长是领导小组组长，或由组长指定\"}}]}]}";
        JSONObject snapshot = EmergencyCommandOrg.snapshot(EmergencyCommandOrg.parseTemplate(raw));
        JSONObject formation = snapshot.getJSONArray("groups").getJSONObject(0).getJSONObject("formation");
        assertEquals(false, formation.getBoolean("standing"));
        assertEquals("非常设，II级启动后成立", formation.getString("mark"));
        assertEquals("启动 II 级（公司级）后，由领导小组指令成立", formation.getString("activate"));
        var shown = EmergencyCommandOrg.show(snapshot, "II", Map.of()).groups().get(0).getFormation();
        assertEquals(false, shown.getStanding());
        assertEquals("组长是领导小组组长，或由组长指定", shown.getLeader());
    }

    @Test
    void chartKeepsSameRowSupportLines() {
        String raw = "{\"levels\":[{\"level\":\"I\",\"groups\":["
                + "{\"id\":\"office\",\"name\":\"办公室\"},"
                + "{\"id\":\"depts\",\"name\":\"职能部门、所属单位\",\"parentId\":\"office\",\"attach\":\"down\",\"line\":\"lead\"},"
                + "{\"id\":\"tech\",\"name\":\"公司技术支持队伍\",\"parentId\":\"depts\",\"attach\":\"row-left\",\"line\":\"support\",\"supportTo\":[\"office\"]},"
                + "{\"id\":\"expert\",\"name\":\"集团公司网络安全专家\",\"parentId\":\"office\",\"attach\":\"row-right\",\"line\":\"support\",\"supportTo\":[\"depts\"]}"
                + "]}]}";
        JSONObject snapshot = EmergencyCommandOrg.snapshot(EmergencyCommandOrg.parseTemplate(raw));
        JSONObject tech = snapshot.getJSONArray("groups").getJSONObject(2);
        assertEquals("row-left", tech.getString("attach"));
        assertEquals("support", tech.getString("line"));
        assertEquals("office", tech.getJSONArray("supportTo").getString(0));
        JSONObject expert = snapshot.getJSONArray("groups").getJSONObject(3);
        assertEquals("row-right", expert.getString("attach"));
        assertEquals("depts", EmergencyCommandOrg.show(snapshot, "I", Map.of()).groups().get(3).getSupportTo().get(0));
    }

    @Test
    void explicitLinkKeepsArrowDirection() {
        String raw = "{\"levels\":[{\"level\":\"I\",\"groups\":["
                + "{\"id\":\"tech\",\"name\":\"公司技术支持队伍\"},"
                + "{\"id\":\"company\",\"name\":\"公司领导小组\"}"
                + "],\"links\":[{\"id\":\"s1\",\"sourceId\":\"tech\",\"targetId\":\"company\",\"kind\":\"support\"}]}]}";
        JSONObject snapshot = EmergencyCommandOrg.snapshot(
                EmergencyCommandOrg.parseTemplate(raw),
                EmergencyCommandOrg.parseLinks(raw));
        JSONObject link = snapshot.getJSONArray("links").getJSONObject(0);
        assertEquals("tech", link.getString("sourceId"));
        assertEquals("company", link.getString("targetId"));
        assertEquals("support", link.getString("kind"));
        assertEquals("company", EmergencyCommandOrg.show(snapshot, "I", Map.of()).links().get(0).getTargetId());
    }

    @Test
    void assignHeadReplacesOnlyThatDepartment() {
        JSONObject snapshot = EmergencyCommandOrg.snapshot(EmergencyCommandOrg.parseTemplate(TEMPLATE));
        JSONObject next = EmergencyCommandOrg.assignHead(snapshot, 0, 15L);
        assertNull(snapshot.getJSONArray("groups").getJSONObject(0).get("headPersonId"));
        assertEquals(15L, next.getJSONArray("groups").getJSONObject(0).getLong("headPersonId"));
        assertNull(next.getJSONArray("groups").getJSONObject(1).get("headPersonId"));
        JSONObject cleared = EmergencyCommandOrg.assignHead(next, 0, null);
        assertNull(cleared.getJSONArray("groups").getJSONObject(0).get("headPersonId"));
        assertThrows(ServiceException.class, () -> EmergencyCommandOrg.assignHead(snapshot, 9, 1L));
    }

    @Test
    void emptyRosterDoesNotShowAStoredPerson() {
        String snapshot = "{\"groups\":["
                + "{\"id\":\"II-company\",\"seats\":[{\"departmentName\":\"办公室（党委办公室）\",\"dutyCode\":\"manager\",\"postName\":\"办公室经理\",\"personIds\":[3828]}]}"
                + "]}";
        var chosen = EmergencyCommandOrg.chosenStandIns(JSON.parseObject(snapshot));
        EmergencyCommandOrgSeatRespVO seat = new EmergencyCommandOrgSeatRespVO();
        seat.setDepartmentName("办公室（党委办公室）");
        seat.setDutyCode("manager");
        seat.setPostName("办公室（党委办公室）主要负责人");
        EmergencyCommandOrg.showConfigured(seat, "II-company", List.of(), chosen, Map.of(3828L, "滕飞"));
        assertTrue(seat.getPersons() == null || seat.getPersons().isEmpty());
    }

    @Test
    void configuredColumnListsEachPersonWithoutASwitch() {
        String snapshot = "{\"groups\":["
                + "{\"id\":\"II-company\",\"seats\":[{\"departmentName\":\"办公室（党委办公室）\",\"dutyCode\":\"manager\",\"postName\":\"办公室经理\",\"personIds\":[3828]}]},"
                + "{\"id\":\"IV-company\",\"seats\":[{\"departmentName\":\"办公室（党委办公室）\",\"dutyCode\":\"manager\",\"postName\":\"办公室经理\",\"personIds\":[3841]}]}"
                + "]}";
        var chosen = EmergencyCommandOrg.chosenStandIns(JSON.parseObject(snapshot));
        EmergencyCommandOrgSeatRespVO seat = new EmergencyCommandOrgSeatRespVO();
        seat.setDepartmentName("办公室（党委办公室）");
        seat.setDutyCode("manager");
        seat.setPostName("办公室（党委办公室）主要负责人");
        EmergencyCommandOrg.showConfigured(seat, "II-company", List.of(3841L, 3828L), chosen, Map.of(3841L, "张玉志", 3828L, "滕飞"));
        assertEquals(2, seat.getPersons().size());
        assertEquals("张玉志", seat.getPersons().get(0).getName());
        assertEquals("滕飞", seat.getPersons().get(1).getName());
        assertTrue(seat.getStandIns() == null || seat.getStandIns().isEmpty());
    }

    @Test
    void standInWritesOnlyThatSeatOnThisEvent() {
        String snapshot = "{\"groups\":["
                + "{\"id\":\"lead\",\"name\":\"公司应急领导小组\",\"seats\":["
                + "{\"role\":\"组长\",\"departmentName\":\"党委书记\",\"dutyCode\":\"manager\",\"postName\":\"党委书记主要负责人\"},"
                + "{\"role\":\"成员\",\"departmentName\":\"办公室（党委办公室）\",\"dutyCode\":\"manager\",\"postName\":\"办公室（党委办公室）主要负责人\"}]},"
                + "{\"id\":\"office\",\"name\":\"办公室\",\"seats\":[{\"role\":\"负责人\",\"departmentName\":\"办公室（党委办公室）\",\"dutyCode\":\"manager\"}]}"
                + "]}";
        JSONObject next = EmergencyCommandOrg.standIn(snapshot, "lead", "党委书记", "manager", 10L);
        assertNull(JSON.parseObject(snapshot).getJSONArray("groups").getJSONObject(0).getJSONArray("seats").getJSONObject(0).get("personIds"));
        assertEquals(2, next.getJSONArray("groups").getJSONObject(0).getJSONArray("seats").size());
        assertEquals(10L, next.getJSONArray("groups").getJSONObject(0).getJSONArray("seats").getJSONObject(0).getJSONArray("personIds").getLong(0));
        assertNull(next.getJSONArray("groups").getJSONObject(0).getJSONArray("seats").getJSONObject(1).get("personIds"));
        assertNull(next.getJSONArray("groups").getJSONObject(1).getJSONArray("seats").getJSONObject(0).get("personIds"));
        assertThrows(ServiceException.class, () -> EmergencyCommandOrg.standIn(snapshot, "missing", "党委书记", "manager", 10L));
    }

    @Test
    void standInDoesNotMatchTheOldPostTitle() {
        String snapshot = "{\"groups\":[{\"id\":\"II-company\",\"name\":\"公司应急领导小组\",\"seats\":[{\"role\":\"组长\",\"postName\":\"组长\"}]}]}";
        assertThrows(ServiceException.class, () -> EmergencyCommandOrg.standIn(
                snapshot, "II-company", "党委书记", "manager", 1627L));
        assertEquals(1, JSON.parseObject(snapshot).getJSONArray("groups").getJSONObject(0).getJSONArray("seats").size());
        String copied = "{\"groups\":[{\"id\":\"II-company\",\"name\":\"公司应急领导小组\",\"seats\":["
                + "{\"role\":\"组长\",\"departmentName\":\"党委书记\",\"dutyCode\":\"manager\",\"postName\":\"党委书记主要负责人\"}]}]}";
        JSONObject next = EmergencyCommandOrg.standIn(copied, "II-company", "党委书记", "manager", 1627L);
        JSONObject again = EmergencyCommandOrg.standIn(next, "II-company", "党委书记", "manager", 3281L);
        var seats = again.getJSONArray("groups").getJSONObject(0).getJSONArray("seats");
        assertEquals(1, seats.size());
        assertEquals(3281L, seats.getJSONObject(0).getJSONArray("personIds").getLong(0));
        EmergencyCommandOrgSeatRespVO seat = new EmergencyCommandOrgSeatRespVO();
        seat.setDepartmentName("党委书记");
        seat.setDutyCode("manager");
        seat.setPostName("党委书记主要负责人");
        EmergencyCommandOrg.showConfigured(
                seat, "II-company", List.of(1627L, 3281L), EmergencyCommandOrg.chosenStandIns(again),
                Map.of(1627L, "喻明哲", 3281L, "吕嘉树"));
        assertEquals(2, seat.getPersons().size());
        assertEquals("喻明哲", seat.getPersons().get(0).getName());
        assertEquals("吕嘉树", seat.getPersons().get(1).getName());
        assertTrue(seat.getStandIns() == null || seat.getStandIns().isEmpty());
    }

    @Test
    void namedDutyListsEveryHolderWithoutASwitch() {
        EmergencyCommandOrgSeatRespVO seat = new EmergencyCommandOrgSeatRespVO();
        seat.setRole("组长");
        seat.setDepartmentName("党委");
        seat.setDutyCode(EmergencyCommandOrg.NAMED_DUTY);
        seat.setPostName("党委书记");
        EmergencyCommandOrg.showNamed(seat, List.of(3391L, 1737L), Map.of(3391L, "卫景行", 1737L, "卫嘉树"));
        assertEquals(2, seat.getPersons().size());
        assertEquals("卫景行", seat.getPersons().get(0).getName());
        assertEquals("卫嘉树", seat.getPersons().get(1).getName());
        assertTrue(seat.getStandIns() == null || seat.getStandIns().isEmpty());

        JSONObject structure = JSON.parseObject("{\"groups\":[{\"id\":\"lead\",\"name\":\"公司应急领导小组\",\"seats\":["
                + "{\"role\":\"组长\",\"departmentName\":\"党委\",\"dutyCode\":\"named\",\"postName\":\"党委书记\"},"
                + "{\"role\":\"成员\",\"departmentName\":\"办公室（党委办公室）\",\"dutyCode\":\"manager\",\"postName\":\"办公室（党委办公室）主要负责人\"}"
                + "]}]}");
        EmergencyCommandOrg.copyRoster(
                structure,
                Map.of("办公室（党委办公室）\nmanager", List.of(1873L)),
                Map.of("党委书记", List.of(3391L, 1737L)));
        JSONArray seats = structure.getJSONArray("groups").getJSONObject(0).getJSONArray("seats");
        assertEquals(2, seats.getJSONObject(0).getJSONArray("personIds").size());
        assertEquals(3391L, seats.getJSONObject(0).getJSONArray("personIds").getLong(0));
        assertEquals(1873L, seats.getJSONObject(1).getJSONArray("personIds").getLong(0));
    }

    @Test
    void rosterSeatShowsBothPostsAndCanSwitch() {
        EmergencyCommandOrgSeatRespVO seat = new EmergencyCommandOrgSeatRespVO();
        seat.setDepartmentName("LNG工程部");
        seat.setDutyCode("manager");
        seat.setPostName("LNG工程部主要负责人");
        Map<Long, String> names = Map.of(1L, "王娜", 2L, "王芳");
        EmergencyCommandOrg.showRosterCorners(seat, "office", List.of(1L), List.of(2L), Map.of(), names);
        assertEquals("王娜", seat.getPersons().get(0).getName());
        assertEquals(2, seat.getStandIns().size());
        assertEquals("A", seat.getStandIns().get(0).getMark());
        assertEquals("王娜", seat.getStandIns().get(0).getName());
        assertEquals("B", seat.getStandIns().get(1).getMark());
        assertEquals("王芳", seat.getStandIns().get(1).getName());

        seat.setDutyCode("deputy");
        EmergencyCommandOrg.showRosterCorners(seat, "office", List.of(1L), List.of(2L), Map.of(), names);
        assertEquals("王芳", seat.getPersons().get(0).getName());

        seat.setDutyCode("manager");
        String snapshot = "{\"groups\":[{\"id\":\"office\",\"seats\":[{\"departmentName\":\"LNG工程部\",\"dutyCode\":\"manager\"}]}]}";
        JSONObject next = EmergencyCommandOrg.standIn(
                snapshot, "office", "LNG工程部", "manager", List.of(2L));
        EmergencyCommandOrg.showRosterCorners(
                seat, "office", List.of(1L), List.of(2L), EmergencyCommandOrg.chosenStandIns(next), names);
        assertEquals("王芳", seat.getPersons().get(0).getName());
        assertEquals(2, seat.getStandIns().size());
    }

    @Test
    void newlyAssignedUsersSkipExpertsAndPeopleAlreadyOnTheGroup() {
        String snapshot = "{\"groups\":[{\"name\":\"现场工作组\",\"levels\":[\"II\"],\"seats\":["
                + "{\"role\":\"组长\",\"personIds\":[1871]},"
                + "{\"role\":\"专家\",\"personIds\":[1372]}"
                + "]}]}";
        List<EmergencyCommandOrg.FieldMember> members = List.of(
                new EmergencyCommandOrg.FieldMember(0, "组长", 1871L, "管道工程部经理"),
                new EmergencyCommandOrg.FieldMember(null, "有关人员", 7173L, "管道工程部副经理"),
                new EmergencyCommandOrg.FieldMember(null, "专家", 1382L, "室主任"),
                new EmergencyCommandOrg.FieldMember(null, "有关人员", 7173L, "管道工程部副经理"));
        List<EmergencyCommandOrg.FieldMember> fresh = EmergencyCommandOrg.newlyAssignedUsers(snapshot, "II", members);
        assertEquals(1, fresh.size());
        assertEquals(7173L, fresh.get(0).personId());
        assertEquals("有关人员", fresh.get(0).role());
    }
}
