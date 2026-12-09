package cn.cheers.x.meeting.agent;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.meeting.api.dto.VideoConferenceCreateReqDTO;
import cn.cheers.x.meeting.api.dto.VideoConferenceParticipantDTO;
import cn.cheers.x.meeting.api.dto.VideoConferenceRespDTO;
import cn.cheers.x.meeting.conference.MeetingConferenceService;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.DutyPostUserRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.DutyPostHolderDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityFieldPageReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import cn.cheers.x.module.dynamicbusiness.api.entity.EntityRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 应急会议智能体。
 *
 * 管什么：按预案里召开这场会议的应急小组，列出组员职务，再调用视频会议创建。
 * 席位上还没有人时，按这座场站往上对上的那一级、这一份预案的 A 岗或 B 岗带出任职人。
 * 写主要负责人的用 A 岗，写负责人的用 B 岗。事件上已经选定的人保持不变。
 * 不管什么：不自己向钉钉建会，不编会议号，不完成步骤，不改事件阶段，不把带出的人写回事件。
 * 点拨打只把号码交给本机电话，不改变通知已发或已读。
 * 禁止：把指挥图上的部门框当成参会人；没有接入号时仍展示一场会议；把 B 岗并进 A 岗。
 */
@Service
public class EmergencyMeetingAgentService {

    static final String BIZ_TYPE = "emergency-event";
    private static final String EVENT_CATALOG = "emergency";
    private static final String PLAN_CATALOG = "emergentcy_plan";
    private static final String USER_CATALOG = "user_account";
    private static final String DEPARTMENT_CATALOG = "department";
    private static final String FACILITY_CATALOG = "facility";
    private static final String ORGANIZATION_CATALOG = "organization";
    private static final String ROSTER_CATALOG = "emergency_command_roster";
    private static final String LEVEL_CATALOG = "emergency_org_level";
    private static final int ORG_WALK_LIMIT = 8;
    private static final int ROSTER_PAGE_SIZE = 200;

    @Resource
    private EntityRpcApi entityRpcApi;
    @Resource
    private DutyPostUserRpcApi dutyPosts;
    @Resource
    private MeetingConferenceService meetings;

    /**
     * 启动这起事件的应急会议。已经创建过则打开原来那场。
     * 窗口要用的会议信息，以及这场站内信是否已发、是否已读，都在返回值里。
     */
    public VideoConferenceRespDTO start(String eventId) {
        EntityRespDTO event = entityRpcApi.getEntity(Long.valueOf(eventId.trim()), EVENT_CATALOG).getCheckedData();
        if (event == null) {
            throw new ServiceException(400, "事件不存在");
        }
        assertOpen(text(field(event, "event_status")));
        Long planId = longId(field(event, "plan_id"));
        if (planId == null) {
            throw new ServiceException(400, "还没选定预案");
        }
        EntityRespDTO plan = entityRpcApi.getEntity(planId, PLAN_CATALOG).getCheckedData();
        if (plan == null) {
            throw new ServiceException(400, "选定的预案已经不在");
        }
        List<PlanMeetingAttendees.Attendee> seats = PlanMeetingAttendees.list(
                field(plan, "command_org_template"),
                text(field(event, "response_level")),
                field(event, "command_org"));
        List<PlanMeetingAttendees.Attendee> attendees = PlanMeetingAttendees.fillUnassigned(
                seats, holdersOnRoster(event));
        if (attendees.isEmpty()) {
            throw new ServiceException(400, "这份预案这一级没有写出应急小组的组员");
        }
        Map<Long, PersonCard> people = people(attendees);
        List<VideoConferenceParticipantDTO> rows = attendees.stream()
                .map(person -> participant(person, people)).toList();
        VideoConferenceCreateReqDTO request = new VideoConferenceCreateReqDTO();
        request.setBizType(BIZ_TYPE);
        request.setBizId(String.valueOf(event.getId()));
        request.setTitle(title(name(event)));
        request.setParticipants(rows);
        VideoConferenceRespDTO meeting = meetings.create(request);
        Map<Long, Boolean> delivery = meetings.deliverMissing(BIZ_TYPE, String.valueOf(event.getId()), rows);
        meeting.setParticipants(shown(rows, delivery));
        return meeting;
    }

    /**
     * 操作人员点了这一行的拨打。
     * 这个人必须在当前名单里，并且已经有联系方式。
     * 不另建会议，不再发站内信，也不改变通知已发或已读。号码由页面交给本机电话播出，这里不拨号。
     */
    public void dialed(String eventId, Long personId) {
        VideoConferenceRespDTO meeting = start(eventId);
        VideoConferenceParticipantDTO target = null;
        for (VideoConferenceParticipantDTO row : meeting.getParticipants()) {
            if (personId.equals(row.getPersonId())) {
                target = row;
                break;
            }
        }
        if (target == null) {
            throw new ServiceException(400, "这个人不在这场会议的名单里");
        }
        if (!StringUtils.hasText(target.getContact())) {
            throw new ServiceException(400, "这个人没有联系方式");
        }
    }

    /**
     * 已经创建过的会议仍用原来的接入号。
     * 窗口每次按当前组员职务重列。通知状态只看这场站内信：发出是已发，读过是已接收。点拨打不改变它。
     */
    private static List<VideoConferenceParticipantDTO> shown(
            List<VideoConferenceParticipantDTO> fresh,
            Map<Long, Boolean> delivery) {
        Map<Long, Boolean> notice = delivery == null ? Map.of() : delivery;
        List<VideoConferenceParticipantDTO> view = new java.util.ArrayList<>();
        for (VideoConferenceParticipantDTO source : fresh) {
            VideoConferenceParticipantDTO row = new VideoConferenceParticipantDTO();
            row.setPost(source.getPost());
            row.setDepartment(source.getDepartment());
            row.setContact(source.getContact());
            row.setPersonId(source.getPersonId());
            row.setName(source.getName());
            boolean sent = source.getPersonId() != null && notice.containsKey(source.getPersonId());
            boolean read = sent && Boolean.TRUE.equals(notice.get(source.getPersonId()));
            row.setNoticeSent(sent);
            row.setNoticeRead(read);
            view.add(row);
        }
        return view;
    }

    /**
     * 席位还没选定人时，读应急指挥人员配置。
     * 集团和公司按自己的型号。直接挂在公司下面的那一级是所属单位。
     * 查找键是级别、部门和职务。主要负责人用 A 岗任职人，负责人用 B 岗。另一级的人不拿过来。
     */
    private Map<String, List<Long>> holdersOnRoster(EntityRespDTO event) {
        Long planId = longId(field(event, "plan_id"));
        Map<String, Long> orgs = orgsAbove(event);
        if (planId == null || orgs.isEmpty()) {
            return Map.of();
        }
        List<EntityRespDTO> rows = new ArrayList<>();
        List<String> tiers = new ArrayList<>();
        Set<Long> postIds = new LinkedHashSet<>();
        for (Map.Entry<String, Long> org : orgs.entrySet()) {
            for (EntityRespDTO row : rosterRows(org.getValue(), planId)) {
                rows.add(row);
                tiers.add(org.getKey());
                addPost(postIds, personId(row, "post_a_id"));
                addPost(postIds, personId(row, "post_b_id"));
            }
        }
        Map<Long, List<Long>> byPost = holdersOf(postIds);
        Map<String, List<Long>> holders = new LinkedHashMap<>();
        for (int index = 0; index < rows.size(); index++) {
            putRoster(holders, tiers.get(index), rows.get(index), byPost);
        }
        return holders;
    }

    /** 场站所属组织往上。每一级用机构层级里设好的那一家，更近的优先。没设级别的跳过。 */
    private Map<String, Long> orgsAbove(EntityRespDTO event) {
        Map<String, Long> found = new LinkedHashMap<>();
        Long facilityId = FacilityOwningFieldCodes.extractId(base(event, "facility_id"));
        if (facilityId == null) {
            return found;
        }
        EntityRespDTO facility = entityRpcApi.getEntity(facilityId, FACILITY_CATALOG).getCheckedData();
        if (facility == null) {
            return found;
        }
        Map<Long, String> levels = orgLevels();
        Long orgId = FacilityOwningFieldCodes.extractId(base(facility, "organization_id"));
        for (int step = 0; step < ORG_WALK_LIMIT && orgId != null; step++) {
            EntityRespDTO org = entityRpcApi.getEntity(orgId, ORGANIZATION_CATALOG).getCheckedData();
            if (org == null || org.getId() == null) {
                break;
            }
            String tier = canonicalLevel(levels.get(org.getId()));
            if (!tier.isEmpty()) {
                found.putIfAbsent(tier, org.getId());
            }
            orgId = FacilityOwningFieldCodes.extractId(base(org, "parentId"));
        }
        return found;
    }

    /** 机构层级目录。没设的节点不在里面。 */
    private Map<Long, String> orgLevels() {
        Map<Long, String> levels = new LinkedHashMap<>();
        List<EntityRespDTO> rows = entityRpcApi.listEntities(LEVEL_CATALOG, null).getCheckedData();
        if (rows == null) {
            return levels;
        }
        for (EntityRespDTO row : rows) {
            Long orgId = FacilityOwningFieldCodes.extractId(field(row, "organization_id"));
            String level = canonicalLevel(text(field(row, "org_level")));
            if (orgId != null && !level.isEmpty()) {
                levels.putIfAbsent(orgId, level);
            }
        }
        return levels;
    }

    /** 集团、公司、所属单位。预案框上的省公司按公司读，所属公司按所属单位读。 */
    private static String canonicalLevel(String raw) {
        String text = text(raw);
        if ("集团".equals(text)) {
            return text;
        }
        if ("公司".equals(text) || "省公司".equals(text)) {
            return "公司";
        }
        if ("所属单位".equals(text) || "所属公司".equals(text)) {
            return "所属单位";
        }
        return "";
    }

    private void putRoster(
            Map<String, List<Long>> holders, String tier, EntityRespDTO row, Map<Long, List<Long>> byPost) {
        String department = text(field(row, "department_name"));
        if (department.isEmpty()) {
            return;
        }
        List<Long> primary = byPost.get(personId(row, "post_a_id"));
        List<Long> backup = byPost.get(personId(row, "post_b_id"));
        if (primary != null && !primary.isEmpty()) {
            holders.putIfAbsent(PlanMeetingAttendees.lookupKey(tier, department, "manager"), primary);
        }
        if (backup != null && !backup.isEmpty()) {
            holders.putIfAbsent(PlanMeetingAttendees.lookupKey(tier, department, "deputy"), backup);
        }
    }

    private Map<Long, List<Long>> holdersOf(Set<Long> postIds) {
        Map<Long, List<Long>> byPost = new LinkedHashMap<>();
        if (postIds.isEmpty()) {
            return byPost;
        }
        List<DutyPostHolderDTO> rows = dutyPosts.listHoldersByDutyPostIds(new ArrayList<>(postIds)).getCheckedData();
        for (DutyPostHolderDTO row : rows == null ? List.<DutyPostHolderDTO>of() : rows) {
            if (row.getDutyPostId() == null || row.getUserId() == null) {
                continue;
            }
            List<Long> people = byPost.computeIfAbsent(row.getDutyPostId(), key -> new ArrayList<>());
            if (!people.contains(row.getUserId())) {
                people.add(row.getUserId());
            }
        }
        return byPost;
    }

    private static void addPost(Set<Long> postIds, Long postId) {
        if (postId != null) {
            postIds.add(postId);
        }
    }

    private List<EntityRespDTO> rosterRows(Long unitId, Long planId) {
        List<EntityRespDTO> rows = new ArrayList<>();
        int pageNo = 1;
        long total = Long.MAX_VALUE;
        while ((long) (pageNo - 1) * ROSTER_PAGE_SIZE < total) {
            EntityFieldPageReqDTO request = new EntityFieldPageReqDTO();
            request.setEntityTypeCode(ROSTER_CATALOG);
            request.setPageNo(pageNo);
            request.setPageSize(ROSTER_PAGE_SIZE);
            request.getFieldEquals().put("unit_registry", ORGANIZATION_CATALOG);
            request.getFieldEquals().put("unit_id", String.valueOf(unitId));
            request.getFieldEquals().put("plan_id", String.valueOf(planId));
            PageResult<EntityRespDTO> page = entityRpcApi.pageEntitiesByFields(request).getCheckedData();
            List<EntityRespDTO> list = page == null || page.getList() == null ? List.of() : page.getList();
            rows.addAll(list);
            total = page == null || page.getTotal() == null ? rows.size() : page.getTotal();
            if (list.size() < ROSTER_PAGE_SIZE) {
                break;
            }
            pageNo++;
        }
        return rows;
    }

    private static Long personId(EntityRespDTO row, String code) {
        String raw = text(field(row, code));
        if (raw.isEmpty()) {
            return null;
        }
        try {
            long id = Long.parseLong(raw);
            return id > 0 ? id : null;
        } catch (NumberFormatException ex) {
            return FacilityOwningFieldCodes.extractId(field(row, code));
        }
    }

    /** 选中人的姓名、部门和手机。部门读部门目录的名称，不把应急小组名称写进来。 */
    private Map<Long, PersonCard> people(List<PlanMeetingAttendees.Attendee> attendees) {
        List<Long> ids = attendees.stream().map(PlanMeetingAttendees.Attendee::personId).filter(id -> id != null).distinct().toList();
        Map<Long, PersonCard> cards = new HashMap<>();
        if (ids.isEmpty()) {
            return cards;
        }
        List<EntityRespDTO> people = entityRpcApi.listEntitiesByIds(ids, USER_CATALOG).getCheckedData();
        if (people == null) {
            return cards;
        }
        Map<Long, String> departments = departmentNames(people);
        for (EntityRespDTO person : people) {
            Long departmentId = FacilityOwningFieldCodes.extractId(base(person, "department_id"));
            String department = departmentId == null ? "" : departments.getOrDefault(departmentId, "部门不存在");
            cards.put(person.getId(), new PersonCard(name(person), department, text(base(person, "mobile"))));
        }
        return cards;
    }

    private Map<Long, String> departmentNames(List<EntityRespDTO> people) {
        List<Long> ids = people.stream()
                .map(person -> FacilityOwningFieldCodes.extractId(base(person, "department_id")))
                .filter(id -> id != null).distinct().toList();
        Map<Long, String> names = new HashMap<>();
        if (ids.isEmpty()) {
            return names;
        }
        List<EntityRespDTO> departments = entityRpcApi.listEntitiesByIds(ids, DEPARTMENT_CATALOG).getCheckedData();
        if (departments == null) {
            return names;
        }
        for (EntityRespDTO department : departments) {
            names.put(department.getId(), name(department));
        }
        return names;
    }

    private static VideoConferenceParticipantDTO participant(
            PlanMeetingAttendees.Attendee attendee, Map<Long, PersonCard> people) {
        VideoConferenceParticipantDTO row = new VideoConferenceParticipantDTO();
        row.setPost(attendee.post());
        row.setPersonId(attendee.personId());
        if (attendee.personId() == null) {
            row.setName("");
            row.setDepartment("");
            row.setContact("");
            return row;
        }
        PersonCard card = people.get(attendee.personId());
        if (card == null) {
            row.setName("人员不存在");
            row.setDepartment("");
            row.setContact("");
            return row;
        }
        row.setName(StringUtils.hasText(card.name()) ? card.name() : "人员不存在");
        row.setDepartment(card.department());
        row.setContact(card.contact());
        return row;
    }

    private record PersonCard(String name, String department, String contact) {
    }

    private static void assertOpen(String status) {
        if ("结案".equals(status)) {
            throw new ServiceException(400, "这起事件已经结案");
        }
        if (!"预警".equals(status) && !"响应中".equals(status)) {
            throw new ServiceException(400, "预警或响应中才能召开应急会议");
        }
    }

    private static String title(String eventName) {
        return StringUtils.hasText(eventName) ? eventName + "应急会议" : "应急会议";
    }

    /** 手机和所属部门只读用户目录的固定列。 */
    private static Object base(EntityRespDTO record, String code) {
        if (record.getBaseFields() == null) {
            return null;
        }
        return record.getBaseFields().get(code);
    }

    private static Object field(EntityRespDTO record, String code) {
        if (record.getCustomFields() != null && record.getCustomFields().get(code) != null) {
            return record.getCustomFields().get(code);
        }
        if (record.getBaseFields() != null) {
            return record.getBaseFields().get(code);
        }
        return null;
    }

    private static String name(EntityRespDTO record) {
        Object raw = record.getBaseFields() == null ? null : record.getBaseFields().get("name");
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private static Long longId(Object raw) {
        if (raw instanceof Number number) {
            return number.longValue();
        }
        if (raw == null || String.valueOf(raw).isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(raw).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
