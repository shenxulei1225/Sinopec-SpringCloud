package cn.cheers.x.meeting.agent;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlanMeetingAttendeesTest {

    private static final String TEMPLATE = "{\"levels\":[{\"level\":\"II\",\"groups\":["
            + "{\"id\":\"lead\",\"name\":\"公司应急领导小组\",\"orgTier\":\"省公司\",\"seats\":["
            + "{\"role\":\"组长\",\"postName\":\"党委书记主要负责人\",\"departmentName\":\"党委书记\",\"dutyCode\":\"manager\"},"
            + "{\"role\":\"成员\",\"postName\":\"办公室主要负责人\",\"departmentName\":\"办公室\",\"dutyCode\":\"manager\"}]},"
            + "{\"id\":\"office\",\"name\":\"公司应急领导小组办公室\",\"orgTier\":\"省公司\",\"seats\":[{\"role\":\"主任\",\"postName\":\"办公室主任\"}]},"
            + "{\"id\":\"special\",\"name\":\"公司各专项突发事件应急领导小组\",\"orgTier\":\"省公司\",\"seats\":[{\"role\":\"组长\",\"postName\":\"管道工程部主管领导\"}]},"
            + "{\"id\":\"dept\",\"name\":\"质量安全环保部\",\"seats\":[{\"role\":\"负责人\",\"postName\":\"经理\"}]},"
            + "{\"id\":\"site\",\"name\":\"现场工作组\",\"seats\":[{\"role\":\"组长\",\"postName\":\"队长\"}]}"
            + "]}]}";

    @Test
    void listsOnlyTheEmergencyGroupSeats() {
        String snapshot = "{\"groups\":["
                + "{\"id\":\"lead\",\"seats\":[{\"personIds\":[9]},{\"personIds\":[]}]},"
                + "{\"id\":\"dept\",\"seats\":[{\"personIds\":[4]}]},"
                + "{\"id\":\"site\",\"seats\":[{\"personIds\":[3]}]}"
                + "]}";
        List<PlanMeetingAttendees.Attendee> rows = PlanMeetingAttendees.list(TEMPLATE, "II", snapshot);
        assertEquals(List.of(
                new PlanMeetingAttendees.Attendee("组长 党委书记主要负责人", "公司\n党委书记\nmanager", 9L),
                new PlanMeetingAttendees.Attendee("成员 办公室主要负责人", "公司\n办公室\nmanager", null)
        ), rows);
    }

    @Test
    void fillsOnlyWhenThatDutyHasOnePerson() {
        List<PlanMeetingAttendees.Attendee> rows = PlanMeetingAttendees.list(TEMPLATE, "II", null);
        List<PlanMeetingAttendees.Attendee> filled = PlanMeetingAttendees.fillUnassigned(rows, Map.of(
                "公司\n党委书记\nmanager", List.of(21L),
                "公司\n办公室\nmanager", List.of(3L, 4L)
        ));
        assertEquals(21L, filled.get(0).personId());
        assertEquals(3L, filled.get(1).personId());
    }

    @Test
    void leavesTheSeatEmptyWhenMoreThanTwoPeopleHoldTheDuty() {
        List<PlanMeetingAttendees.Attendee> rows = PlanMeetingAttendees.list(TEMPLATE, "II", null);
        List<PlanMeetingAttendees.Attendee> filled = PlanMeetingAttendees.fillUnassigned(rows, Map.of(
                "公司\n办公室\nmanager", List.of(3L, 4L, 5L)
        ));
        assertNull(filled.get(1).personId());
    }

    @Test
    void keepsThePersonAlreadyChosenOnTheSeat() {
        String snapshot = "{\"groups\":[{\"id\":\"lead\",\"seats\":[{\"personIds\":[9]},{\"personIds\":[]}]}]}";
        List<PlanMeetingAttendees.Attendee> rows = PlanMeetingAttendees.list(TEMPLATE, "II", snapshot);
        List<PlanMeetingAttendees.Attendee> filled = PlanMeetingAttendees.fillUnassigned(rows, Map.of(
                "公司\n党委书记\nmanager", List.of(21L)
        ));
        assertEquals(9L, filled.get(0).personId());
    }

    @Test
    void officeSeatUsesTheDepartmentAndDuty() {
        String template = "{\"levels\":[{\"level\":\"II\",\"groups\":["
                + "{\"id\":\"lead\",\"name\":\"公司应急领导小组\",\"orgTier\":\"省公司\",\"seats\":["
                + "{\"role\":\"成员\",\"postName\":\"办公室（党委办公室）主要负责人\",\"departmentName\":\"办公室（党委办公室）\",\"dutyCode\":\"manager\"}]}]}]}";
        List<PlanMeetingAttendees.Attendee> rows = PlanMeetingAttendees.list(template, "II", null);
        assertEquals("公司\n办公室（党委办公室）\nmanager", rows.get(0).dutyName());
        assertEquals("成员 办公室（党委办公室）主要负责人", rows.get(0).post());
    }

    @Test
    void aTitleThatIsNotARosterDutyIsNotLookedUp() {
        String template = "{\"levels\":[{\"level\":\"II\",\"groups\":["
                + "{\"id\":\"lead\",\"name\":\"公司应急领导小组\",\"orgTier\":\"省公司\",\"seats\":["
                + "{\"role\":\"主任\",\"postName\":\"办公室主任\",\"dutyCode\":\"pipeline-principal\"}]}]}]}";
        List<PlanMeetingAttendees.Attendee> rows = PlanMeetingAttendees.list(template, "II", null);
        assertEquals("", rows.get(0).dutyName());
    }

    @Test
    void affiliatedUnitLeadershipIsNotInTheMeeting() {
        String template = "{\"levels\":[{\"level\":\"II\",\"groups\":["
                + "{\"id\":\"unit\",\"name\":\"所属单位应急领导小组\",\"orgTier\":\"所属公司\",\"seats\":["
                + "{\"role\":\"组长\",\"postName\":\"组长\"},{\"role\":\"副组长\",\"postName\":\"副组长\"},{\"role\":\"成员\",\"postName\":\"成员\"}]},"
                + "{\"id\":\"lead\",\"name\":\"公司应急领导小组\",\"orgTier\":\"省公司\",\"seats\":["
                + "{\"role\":\"组长\",\"postName\":\"党委书记主要负责人\",\"departmentName\":\"党委书记\",\"dutyCode\":\"manager\"}]}"
                + "]}]}";
        List<PlanMeetingAttendees.Attendee> rows = PlanMeetingAttendees.list(template, "II", null);
        assertEquals(1, rows.size());
        assertEquals("组长 党委书记主要负责人", rows.get(0).post());
    }

    @Test
    void seatWithoutAPersonStaysUnassigned() {
        List<PlanMeetingAttendees.Attendee> rows = PlanMeetingAttendees.list(TEMPLATE, "II", null);
        assertEquals(2, rows.size());
        assertEquals("组长 党委书记主要负责人", rows.get(0).post());
        assertNull(rows.get(0).personId());
        assertEquals("成员 办公室主要负责人", rows.get(1).post());
    }
}
