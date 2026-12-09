package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.ResponseOrderOptionRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandAssignFieldReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandAssignHeadReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandNodeDutyRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandAssignSeatReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandStandInReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgGroupRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgPersonRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgSeatRespVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.DutyPostUserRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.DutyPostHolderDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import cn.cheers.x.system.api.notify.NoticeDispatchApi;
import cn.cheers.x.system.api.notify.dto.NoticeDispatchReqDTO;
import cn.cheers.x.system.api.notify.dto.NoticeDispatchRespDTO;
import cn.cheers.x.system.api.notify.dto.NoticeRecipientDTO;
import cn.cheers.x.system.api.user.AdminUserApi;
import cn.cheers.x.system.api.user.dto.AdminUserRespDTO;
import lombok.extern.slf4j.Slf4j;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.cheers.x.emergency.command.service.RecordFields.field;

/**
 * 这起事件的指挥组名单：启动时抄下、指挥页显示、指挥人员给席位选人。
 *
 * 管什么：
 * - 启动响应时，把这座场站在应急指挥人员配置里当时的分管领导、经理、副经理抄到这一起事件上。
 * - 指挥页显示当前等级的图。负责人的姓名、电话、邮箱按人员编号查出来。
 * - 还没启动时，常设指挥图按这座场站、这一份预案里当前这个部门的人带出。已经启动后，只读抄在事件上的人。打开时不写回事件。分管领导和副经理各显示一位。经理这一格默认显示经理，副经理有人时可以换成副经理。
 * - 现场调整一个部门的负责人：只换这一格，交给「确定指挥组人员」写回事件。
 * - 指派现场工作组：I 级和 II 级时，按这一起事件给人、加人、删人。只写这一起事件，不改预案，也不改应急指挥人员配置。写上之后，这次新加的组织架构人员交给通知服务。
 * 不管什么：预案页怎么画图，编辑写在预案上。也不改场站上的任职。不成立应急指挥小组，那个入口已经去掉。不决定走站内信、邮件还是短信。
 * 禁止：直接改事件字段；同一职务超过两个人时挑一个；查不到的编号拿别的名字顶上；启动之后再按预案重算名单；打开指挥图时把带出的人写回事件；在这里直接发站内信、邮件或短信。
 */
@Service
@Slf4j
public class EmergencyCommandOrgService {

    private static final String OP_ASSIGN_SEAT = "assign_command_seat";
    private static final String OP_ASSIGN_FIELD = "assign_field_group";
    /** 现场工作组。名称与职务管理里的节点相同。I 级和 II 级才指派，人写在这一起事件上。 */
    private static final String FIELD_GROUP = "现场工作组";
    /** 通知服务里「指派到现场工作组」的编码。方式由那个编码的配置决定。 */
    private static final String FIELD_GROUP_NOTICE = "field_group_assigned";
    private static final int SEARCH_PAGE_SIZE = 20;
    private static final String FACILITY_CATALOG = "facility";
    private static final String ORGANIZATION_CATALOG = "organization";
    private static final int ORG_WALK_LIMIT = 8;

    @Resource
    private DynamicRecordGateway records;
    @Resource
    private EmergencyOrgLevelService orgLevels;
    @Resource
    private EmergencyCommandRosterService roster;
    @Resource
    private OwningUnitResolver owningUnitResolver;
    @Resource
    private DutyPostUserRpcApi dutyPostUsers;
    @Resource
    private EmergencyCommandNodeDutyService nodeDuties;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private NoticeDispatchApi noticeDispatchApi;

    /**
     * 启动时写到事件上的指挥图。
     * 有场站时从场站的所属组织往上抄人。没有场站时从管线段的所属组织往上抄人。两栏都没有时负责人空着。
     */
    public JSONObject snapshot(EntityRespDTO plan, EntityRespDTO event) {
        Object template = field(plan, EmergencyCommandFields.COMMAND_ORG_TEMPLATE);
        JSONObject structure = EmergencyCommandOrg.snapshot(
                EmergencyCommandOrg.parseTemplate(template),
                EmergencyCommandOrg.parseLinks(template));
        Long facilityId = facilityOf(event);
        Long pipelineId = pipelineOf(event);
        EmergencyCommandOrg.copyRoster(
                structure,
                roster.pairs(facilityId, pipelineId, plan.getId()),
                namedHolders(facilityId, pipelineId, structure));
        return structure;
    }

    /**
     * 指挥页显示的当前等级指挥图。姓名、电话、邮箱按人员编号一次查出。
     *
     * @param level 指挥页正在执行的那一档：分了等级时是事件上的响应等级，没分等级时是「应急响应」那一档的编码
     */
    /**
     * 这起事件上公司应急领导小组的组长姓名。
     * 席位上没有人，或用户目录里没有这个人时返回空，不另找一个人。
     */
    /**
     * 指令单上能选的人。只含这起事件这一级指挥机构里已经写下的人。
     * 目录里没有姓名时这一项不出现。
     */
    public List<ResponseOrderOptionRespVO> orderPeople(EntityRespDTO event, String level) {
        List<ResponseOrderOptionRespVO> options = new ArrayList<>();
        if (event == null) {
            return options;
        }
        List<EmergencyCommandOrg.OrderSeat> seats = EmergencyCommandOrg.orderSeats(
                field(event, EmergencyCommandFields.COMMAND_ORG), level);
        Set<Long> ids = new LinkedHashSet<>();
        for (EmergencyCommandOrg.OrderSeat seat : seats) {
            ids.add(seat.personId());
        }
        Map<Long, EmergencyCommandOrg.Contact> found = contacts(ids);
        for (EmergencyCommandOrg.OrderSeat seat : seats) {
            EmergencyCommandOrg.Contact contact = found.get(seat.personId());
            String name = contact == null ? "" : text(contact.name());
            if (name.isEmpty() || EmergencyCommandOrg.MISSING_PERSON.equals(name)) {
                continue;
            }
            String role = seat.role().isEmpty() ? "" : seat.role() + " · ";
            ResponseOrderOptionRespVO option = new ResponseOrderOptionRespVO();
            option.setValue(seat.groupName() + " · " + role + name);
            option.setLabel(option.getValue());
            options.add(option);
        }
        return options;
    }

    /** 这一级指挥机构里的组。指令单上的受理单位和受令单位不从这里选。 */
    public List<ResponseOrderOptionRespVO> orderGroups(EntityRespDTO event, String level) {
        List<ResponseOrderOptionRespVO> options = new ArrayList<>();
        if (event == null) {
            return options;
        }
        for (String name : EmergencyCommandOrg.orderGroupNames(field(event, EmergencyCommandFields.COMMAND_ORG), level)) {
            ResponseOrderOptionRespVO option = new ResponseOrderOptionRespVO();
            option.setValue(name);
            option.setLabel(name);
            options.add(option);
        }
        return options;
    }

    public String companyLeadershipLeaderName(EntityRespDTO event, String level) {
        if (event == null) {
            return "";
        }
        Long personId = EmergencyCommandOrg.companyLeadershipLeaderId(
                field(event, EmergencyCommandFields.COMMAND_ORG), level);
        if (personId == null) {
            return "";
        }
        EmergencyCommandOrg.Contact contact = contacts(Set.of(personId)).get(personId);
        return contact == null ? "" : text(contact.name());
    }

    public EmergencyCommandOrg.Shown show(EntityRespDTO event, String level) {
        Object snapshot = field(event, EmergencyCommandFields.COMMAND_ORG);
        Map<Long, EmergencyCommandOrg.Contact> people = contacts(EmergencyCommandOrg.personIds(snapshot, level));
        mergeExpertContacts(snapshot, level, people);
        return EmergencyCommandOrg.show(snapshot, level, people, true);
    }

    /**
     * 常设指挥图上的人，只读所属组织往上对上的那一级、这一份预案已经选的人。
     * 有场站时从场站往上。没有场站时从管线段往上。
     * 写主要负责人或负责人的格子，A 岗和 B 岗都有任职人时两个岗都显示，可以换成另一岗。
     * 公司应急领导小组里写成具体职务的格子，从这家公司的职务任职读取。正式任命了几位列几位，不给 A、B 岗。
     * 所属单位应急领导小组这一框，名称改成这起事件读出的单位，第二行是应急领导小组。
     * 成员是这一家单位、这一份预案里各部门已经选好的主要负责人职务和当时的任职人。
     * 预案上没有部门的组长、副组长、成员三行不留在图上。定不出单位时，这一框保持预案上的写法。
     * 生病、调拨时的代理不是又一位在任者。不写回事件。
     * 没选职务或职务上没有人时，这一行只有职务。不拿其他单位的人。具体职务不改去读 A/B。
     * 现场工作组不读人员配置，只显示这一起事件上公司已经指派的人。
     */
    public void fillStandingHolders(List<EmergencyCommandOrgGroupRespVO> groups, EntityRespDTO event) {
        if (groups == null || groups.isEmpty() || event == null) {
            return;
        }
        Long planId = FacilityOwningFieldCodes.extractId(field(event, EmergencyCommandFields.PLAN_ID));
        Long facilityId = facilityOf(event);
        Long pipelineId = pipelineOf(event);
        Map<String, List<Long>> live = roster.pairs(facilityId, pipelineId, planId);
        Map<String, List<Long>> posts = namedHolders(facilityId, pipelineId, groups);
        Object snapshot = field(event, EmergencyCommandFields.COMMAND_ORG);
        Map<String, Long> chosen = EmergencyCommandOrg.chosenStandIns(snapshot);
        List<Long> fieldPeople = EmergencyCommandOrg.fieldAssignees(snapshot, text(field(event, EmergencyCommandFields.RESPONSE_LEVEL)));
        Set<Long> named = new LinkedHashSet<>(chosen.values());
        named.addAll(fieldPeople);
        for (EmergencyCommandOrgGroupRespVO group : groups) {
            if (group.getSeats() == null || FIELD_GROUP.equals(text(group.getName()))) {
                continue;
            }
            for (EmergencyCommandOrgSeatRespVO seat : group.getSeats()) {
                named.addAll(holdersForNames(seat, live, posts));
            }
        }
        named.remove(null);
        Map<Long, String> personNames = names(named);
        String shownLevel = text(field(event, EmergencyCommandFields.RESPONSE_LEVEL));
        personNames.putAll(expertNames(EmergencyCommandOrg.expertAssigneeIds(snapshot, shownLevel)));
        for (EmergencyCommandOrgGroupRespVO group : groups) {
            if (group.getSeats() == null) {
                continue;
            }
            if (FIELD_GROUP.equals(text(group.getName()))) {
                EmergencyCommandOrg.showFieldGroup(group, snapshot, shownLevel, personNames);
                continue;
            }
            for (EmergencyCommandOrgSeatRespVO seat : group.getSeats()) {
                List<Long> pair = holdersOf(seat, live, posts);
                if (EmergencyCommandOrg.isNamedDuty(dutyOf(seat))) {
                    EmergencyCommandOrg.showNamed(seat, pair, personNames);
                } else if (EmergencyCommandOrg.usesRosterPosts(dutyOf(seat))) {
                    EmergencyCommandOrg.showRosterCorners(
                            seat,
                            group.getId(),
                            live.get(EmergencyCommandOrg.rosterKey(departmentOf(seat), "manager")),
                            live.get(EmergencyCommandOrg.rosterKey(departmentOf(seat), "deputy")),
                            chosen,
                            personNames);
                } else {
                    EmergencyCommandOrg.showConfigured(seat, group.getId(), pair, chosen, personNames);
                }
            }
        }
        showOwningUnitLeadership(groups, event, planId, facilityId, pipelineId);
    }

    /**
     * 指挥图上的所属单位应急领导小组。
     * 框上第一行是这起事件从场站或管线读出的单位。第二行是应急领导小组。
     * 名单是这一家、这一份预案里已经选好的各部门主要负责人。有任职人时姓名接在职务后面。
     * 不把预案上没有部门的组长、副组长、成员留在图上。现场工作组不走这里。不写回事件。
     * 定不出单位时不改这一框。
     */
    private void showOwningUnitLeadership(
            List<EmergencyCommandOrgGroupRespVO> groups,
            EntityRespDTO event,
            Long planId,
            Long facilityId,
            Long pipelineId) {
        EmergencyCommandOrgGroupRespVO box = null;
        for (EmergencyCommandOrgGroupRespVO group : groups) {
            if ("所属单位应急领导小组".equals(text(group.getName()))) {
                box = group;
                break;
            }
        }
        if (box == null || event == null) {
            return;
        }
        var unit = owningUnitResolver.resolve(pipelineId, facilityId);
        String unitName = unit == null || unit.getUnitName() == null ? "" : unit.getUnitName().trim();
        Long unitId = unitIdOf(unit == null ? null : unit.getUnitId());
        if (unitName.isEmpty() || unitId == null) {
            return;
        }
        List<EmergencyCommandRosterService.UnitManagerPost> posts = roster.unitManagerPosts(unitId, planId);
        Set<Long> holderIds = new LinkedHashSet<>();
        for (EmergencyCommandRosterService.UnitManagerPost post : posts) {
            if (post.holderIds() != null) {
                holderIds.addAll(post.holderIds());
            }
        }
        box.setName(unitName);
        box.setSecondName("应急领导小组");
        box.setSeats(unitLeadershipSeats(posts, names(holderIds)));
    }

    /** 每一行是成员和这个部门的主要负责人职务。没有任职人时只留职务。 */
    static List<EmergencyCommandOrgSeatRespVO> unitLeadershipSeats(
            List<EmergencyCommandRosterService.UnitManagerPost> posts, Map<Long, String> personNames) {
        List<EmergencyCommandOrgSeatRespVO> seats = new ArrayList<>();
        Map<Long, String> names = personNames == null ? Map.of() : personNames;
        int index = 0;
        for (EmergencyCommandRosterService.UnitManagerPost post : posts == null ? List.<EmergencyCommandRosterService.UnitManagerPost>of() : posts) {
            if (post == null || !StringUtils.hasText(post.postName())) {
                continue;
            }
            EmergencyCommandOrgSeatRespVO seat = new EmergencyCommandOrgSeatRespVO();
            seat.setIndex(index);
            seat.setRole("成员");
            seat.setPostName(post.postName().trim());
            seat.setDepartmentName(post.departmentName() == null ? "" : post.departmentName().trim());
            List<EmergencyCommandOrgPersonRespVO> people = new ArrayList<>();
            for (Long holderId : post.holderIds() == null ? List.<Long>of() : post.holderIds()) {
                if (holderId == null) {
                    continue;
                }
                EmergencyCommandOrgPersonRespVO person = new EmergencyCommandOrgPersonRespVO();
                person.setId(String.valueOf(holderId));
                String name = names.get(holderId);
                person.setName(name == null || name.isBlank() ? "人员不存在" : name);
                people.add(person);
            }
            seat.setPersons(people);
            seat.setStandIns(List.of());
            seats.add(seat);
            index++;
        }
        return seats;
    }

    private static Long unitIdOf(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            long id = Long.parseLong(raw.trim());
            return id > 0 ? id : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 固定职务上的人。按这家公司、这个职务名称读取职务任职。
     * 有场站时公司取场站所属组织往上标成公司的那一家。没有场站时从管线段往上。
     * 没有公司、或这个职务没人时，这一格没有人。不从人员配置的主要负责人和负责人里挑。
     */
    private Map<String, List<Long>> namedHolders(
            Long facilityId, Long pipelineSegmentId, List<EmergencyCommandOrgGroupRespVO> groups) {
        List<String> posts = new ArrayList<>();
        if (groups != null) {
            for (EmergencyCommandOrgGroupRespVO group : groups) {
                if (group.getSeats() == null) {
                    continue;
                }
                for (EmergencyCommandOrgSeatRespVO seat : group.getSeats()) {
                    if (EmergencyCommandOrg.isNamedDuty(dutyOf(seat)) && StringUtils.hasText(seat.getPostName())) {
                        posts.add(seat.getPostName().trim());
                    }
                }
            }
        }
        return loadNamed(facilityId, pipelineSegmentId, posts);
    }

    /** 启动抄录时，从已经展开的指挥图里收集固定职务。 */
    private Map<String, List<Long>> namedHolders(Long facilityId, Long pipelineSegmentId, JSONObject structure) {
        List<String> posts = new ArrayList<>();
        JSONArray groups = structure == null ? null : structure.getJSONArray("groups");
        if (groups != null) {
            for (int index = 0; index < groups.size(); index++) {
                JSONObject group = groups.getJSONObject(index);
                JSONArray seats = group == null ? null : group.getJSONArray("seats");
                if (seats == null) {
                    continue;
                }
                for (int seatIndex = 0; seatIndex < seats.size(); seatIndex++) {
                    JSONObject seat = seats.getJSONObject(seatIndex);
                    if (seat == null || !EmergencyCommandOrg.isNamedDuty(text(seat.get("dutyCode")))) {
                        continue;
                    }
                    String post = text(seat.get("postName"));
                    if (!post.isEmpty()) {
                        posts.add(post);
                    }
                }
            }
        }
        return loadNamed(facilityId, pipelineSegmentId, posts);
    }

    private Map<String, List<Long>> loadNamed(Long facilityId, Long pipelineSegmentId, List<String> posts) {
        Map<String, List<Long>> holders = new LinkedHashMap<>();
        if (posts == null || posts.isEmpty()) {
            return holders;
        }
        Long companyId = roster.organizationAt(facilityId, pipelineSegmentId, "公司");
        if (companyId == null) {
            return holders;
        }
        var result = dutyPostUsers.listHoldersOnCompany(companyId, posts);
        if (result == null) {
            return holders;
        }
        List<DutyPostHolderDTO> rows = result.getCheckedData();
        if (rows == null) {
            return holders;
        }
        for (DutyPostHolderDTO row : rows) {
            if (row.getUserId() == null || !StringUtils.hasText(row.getDutyName())) {
                continue;
            }
            holders.computeIfAbsent(row.getDutyName().trim(), key -> new ArrayList<>()).add(row.getUserId());
        }
        return holders;
    }

    /** 点中的人在这一岗上时，返回这一岗的全部任职人。不在时返回空。 */
    private static List<Long> sideContaining(List<Long> holders, Long personId) {
        if (personId == null || holders == null || !holders.contains(personId)) {
            return null;
        }
        return holders;
    }

    /** 查姓名时要带上的人。主要负责人和负责人把 A、B 两岗都带上。具体职务只带这个职务的任职人。 */
    private static List<Long> holdersForNames(
            EmergencyCommandOrgSeatRespVO seat,
            Map<String, List<Long>> rosterPairs,
            Map<String, List<Long>> namedPosts) {
        if (!EmergencyCommandOrg.usesRosterPosts(dutyOf(seat))) {
            List<Long> pair = holdersOf(seat, rosterPairs, namedPosts);
            return pair == null ? List.of() : pair;
        }
        List<Long> holders = new ArrayList<>();
        List<Long> primary = rosterPairs.get(EmergencyCommandOrg.rosterKey(departmentOf(seat), "manager"));
        List<Long> backup = rosterPairs.get(EmergencyCommandOrg.rosterKey(departmentOf(seat), "deputy"));
        if (primary != null) {
            holders.addAll(primary);
        }
        if (backup != null) {
            holders.addAll(backup);
        }
        return holders;
    }

    /** 具体职务按职务名称取人。主要负责人取 A 岗，负责人取 B 岗。分管领导不取人。 */
    private static List<Long> holdersOf(
            EmergencyCommandOrgSeatRespVO seat,
            Map<String, List<Long>> rosterPairs,
            Map<String, List<Long>> namedPosts) {
        if (EmergencyCommandOrg.isNamedDuty(dutyOf(seat))) {
            String post = seat.getPostName() == null ? "" : seat.getPostName().trim();
            return namedPosts.getOrDefault(post, List.of());
        }
        return rosterPairs.get(EmergencyCommandOrg.rosterKey(departmentOf(seat), dutyOf(seat)));
    }

    /** 这一格在预案上写下的部门。空着就不是人员配置里的一格。 */
    private static String departmentOf(EmergencyCommandOrgSeatRespVO seat) {
        return seat.getDepartmentName() == null ? "" : seat.getDepartmentName().trim();
    }

    /** 这一格在预案上写下的职务编号。空着就不是人员配置里的一格。 */
    private static String dutyOf(EmergencyCommandOrgSeatRespVO seat) {
        return seat.getDutyCode() == null ? "" : seat.getDutyCode().trim();
    }

    /**
     * 启动响应之后，把主要负责人或负责人这一格换成 A 岗或 B 岗。
     * 点中的人必须是这两岗里的任职人。换成哪一岗，就把这一岗的任职人全部写上。
     * 具体职务和分管领导不能从这里换。不改预案，也不改职务任职。
     *
     * @throws ServiceException 事件不存在、已结案、还没启动、这一格不能换岗、人员不在 A 岗或 B 岗上
     */
    public void standIn(EmergencyCommandStandInReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        if (EmergencyCommandFields.STATUS_CLOSED.equals(text(field(event, EmergencyCommandFields.EVENT_STATUS)))) {
            throw new ServiceException(400, "这起事件已经结案");
        }
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        if (!EmergencyCommandFields.STATUS_RESPONDING.equals(status)
                && !EmergencyCommandFields.STATUS_AFTERMATH.equals(status)) {
            throw new ServiceException(400, "启动响应后才能调整这一格的人");
        }
        Long planId = FacilityOwningFieldCodes.extractId(field(event, EmergencyCommandFields.PLAN_ID));
        EmergencyCommandOrgSeatRespVO planSeat = planSeat(planId, text(field(event, EmergencyCommandFields.RESPONSE_LEVEL)),
                reqVO.getGroupId(), reqVO.getSeatIndex());
        String department = planSeat == null ? "" : departmentOf(planSeat);
        String dutyCode = planSeat == null ? "" : dutyOf(planSeat);
        if (!EmergencyCommandOrg.usesRosterPosts(dutyCode)) {
            throw new ServiceException(400, "这一格不设可切换的 A、B 岗");
        }
        Map<String, List<Long>> pairs = roster.pairs(facilityOf(event), pipelineOf(event), planId);
        List<Long> side = sideContaining(pairs.get(EmergencyCommandOrg.rosterKey(department, "manager")), reqVO.getPersonId());
        if (side == null) {
            side = sideContaining(pairs.get(EmergencyCommandOrg.rosterKey(department, "deputy")), reqVO.getPersonId());
        }
        if (side == null) {
            throw new ServiceException(400, "只能换成这一格 A 岗或 B 岗上的人");
        }
        Object snapshot = field(event, EmergencyCommandFields.COMMAND_ORG);
        JSONObject next = EmergencyCommandOrg.standIn(
                snapshot, reqVO.getGroupId(), department, dutyCode, side);
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("commandOrg", next);
        inputs.put("groupName", groupName(next, reqVO.getGroupId()));
        inputs.put("role", reqVO.getRole() == null ? "" : reqVO.getRole().trim());
        records.runOperation(EmergencyCommandFields.EVENT_CATALOG, event.getId(), OP_ASSIGN_SEAT, inputs);
    }

    /**
     * 指挥图上被点中的那一格。部门和职务编号只读预案，不从职务名称里拆。
     */
    private EmergencyCommandOrgSeatRespVO planSeat(Long planId, String level, String groupId, Integer seatIndex) {
        if (planId == null || groupId == null || seatIndex == null || seatIndex < 0) {
            return null;
        }
        EntityRespDTO plan = records.get(planId, EmergencyCommandFields.PLAN_CATALOG);
        if (plan == null) {
            return null;
        }
        EmergencyCommandOrg.Shown chart = EmergencyCommandOrg.standing(
                field(plan, EmergencyCommandFields.COMMAND_ORG_TEMPLATE), level);
        if (chart.groups() == null) {
            return null;
        }
        for (EmergencyCommandOrgGroupRespVO group : chart.groups()) {
            if (group == null || !groupId.equals(group.getId()) || group.getSeats() == null) {
                continue;
            }
            if (seatIndex < group.getSeats().size()) {
                return group.getSeats().get(seatIndex);
            }
        }
        return null;
    }

    private static String groupName(JSONObject snapshot, String groupId) {
        if (snapshot == null || snapshot.getJSONArray("groups") == null) {
            return "";
        }
        for (int index = 0; index < snapshot.getJSONArray("groups").size(); index++) {
            JSONObject group = snapshot.getJSONArray("groups").getJSONObject(index);
            if (group != null && groupId.equals(String.valueOf(group.get("id")))) {
                Object name = group.get("name");
                return name == null ? "" : String.valueOf(name);
            }
        }
        return "";
    }

    /**
     * 给一个席位选定人员。只换这一个席位的人，其余席位和预案都不改。
     *
     * @throws ServiceException 事件不存在、已结案、不在响应中或后期处置、席位位置不对、人员编号不存在
     */
    public void assign(EmergencyCommandAssignSeatReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        if (EmergencyCommandFields.STATUS_CLOSED.equals(text(field(event, EmergencyCommandFields.EVENT_STATUS)))) {
            throw new ServiceException(400, "这起事件已经结案");
        }
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        if (!EmergencyCommandFields.STATUS_RESPONDING.equals(status)
                && !EmergencyCommandFields.STATUS_AFTERMATH.equals(status)) {
            throw new ServiceException(400, "启动响应后才能选指挥组人员");
        }
        List<Long> personIds = new ArrayList<>(new LinkedHashSet<>(reqVO.getPersonIds()));
        Set<Long> missing = new LinkedHashSet<>(personIds);
        missing.removeAll(names(new LinkedHashSet<>(personIds)).keySet());
        if (!missing.isEmpty()) {
            throw new ServiceException(400, "用户目录里没有这些人员：" + missing);
        }
        Object snapshot = field(event, EmergencyCommandFields.COMMAND_ORG);
        JSONObject next = EmergencyCommandOrg.assign(snapshot, reqVO.getGroupIndex(), reqVO.getSeatIndex(), personIds);
        String[] label = EmergencyCommandOrg.seatLabel(snapshot, reqVO.getGroupIndex(), reqVO.getSeatIndex());
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("commandOrg", next);
        inputs.put("groupName", label[0]);
        inputs.put("role", label[1]);
        records.runOperation(EmergencyCommandFields.EVENT_CATALOG, event.getId(), OP_ASSIGN_SEAT, inputs);
    }

    /**
     * 调整一个部门的负责人。只换这一格。人员编号空着就是清空。
     *
     * @throws ServiceException 事件不存在、已结案、不在响应中或后期处置、部门位置不对、人员编号不存在
     */
    public void assignHead(EmergencyCommandAssignHeadReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        if (EmergencyCommandFields.STATUS_CLOSED.equals(text(field(event, EmergencyCommandFields.EVENT_STATUS)))) {
            throw new ServiceException(400, "这起事件已经结案");
        }
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        if (!EmergencyCommandFields.STATUS_RESPONDING.equals(status)
                && !EmergencyCommandFields.STATUS_AFTERMATH.equals(status)) {
            throw new ServiceException(400, "启动响应后才能调整部门负责人");
        }
        if (reqVO.getPersonId() != null && names(Set.of(reqVO.getPersonId())).isEmpty()) {
            throw new ServiceException(400, "用户目录里没有这个人员：" + reqVO.getPersonId());
        }
        Object snapshot = field(event, EmergencyCommandFields.COMMAND_ORG);
        JSONObject next = EmergencyCommandOrg.assignHead(snapshot, reqVO.getGroupIndex(), reqVO.getPersonId());
        String groupName = text(next.getJSONArray("groups").getJSONObject(reqVO.getGroupIndex()).get("name"));
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("commandOrg", next);
        inputs.put("groupName", groupName);
        inputs.put("role", "负责人");
        records.runOperation(EmergencyCommandFields.EVENT_CATALOG, event.getId(), OP_ASSIGN_SEAT, inputs);
    }

    /**
     * 指派这一起事件的现场工作组。已有职务可以换人，也可以空着。
     * 职务管理里标明可以多条的，可以再加一条，多出来的一条可以删掉。只能一条的不能再加。
     * 人从组织架构里选。只写这一起事件，不改预案，也不改应急指挥人员配置。
     * 写成功之后，这次新加的组织架构人员交给通知服务。已经在组里的人和专家不送。通知失败不撤回这次写入。
     *
     * @throws ServiceException 事件不存在、未启动、已结案、等级不够、这一级没有现场工作组、职务不对、人员编号不存在
     */
    public void assignFieldGroup(EmergencyCommandAssignFieldReqVO reqVO) {
        EntityRespDTO event = requireEvent(reqVO.getEventId());
        assertAssignable(event);
        String level = commandLevel(event);
        if (!EmergencyCommandOrg.showsFieldGroup(level)) {
            throw new ServiceException(400, "现场工作组只在 I 级和 II 级指派");
        }
        EmergencyCommandOrgGroupRespVO field = fieldGroup(show(event, level).groups());
        if (field == null || field.getSeats() == null || field.getSeats().isEmpty()) {
            throw new ServiceException(400, "这份预案这一级没有现场工作组");
        }
        Map<String, Boolean> repeatable = fieldDutyRepeatable();
        List<EmergencyCommandOrg.FieldMember> members = new ArrayList<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        Set<Integer> usedSeats = new LinkedHashSet<>();
        Set<Long> personIds = new LinkedHashSet<>();
        Set<Long> expertIds = new LinkedHashSet<>();
        for (EmergencyCommandAssignFieldReqVO.Member member : reqVO.getMembers()) {
            String role = member.getRole() == null ? "" : member.getRole().trim();
            if (!repeatable.containsKey(role)) {
                throw new ServiceException(400, "现场工作组没有这个职务：" + role);
            }
            Integer seatIndex = member.getSeatIndex();
            if (seatIndex != null) {
                if (seatIndex < 0 || seatIndex >= field.getSeats().size()) {
                    throw new ServiceException(400, "这个席位已经不在这起事件的指挥机构里");
                }
                if (!usedSeats.add(seatIndex)) {
                    throw new ServiceException(400, "同一个职务选了两次");
                }
            }
            int count = counts.merge(role, 1, Integer::sum);
            if (!Boolean.TRUE.equals(repeatable.get(role)) && count > 1) {
                throw new ServiceException(400, role + "只能有一条");
            }
            if (member.getPersonId() != null) {
                if ("专家".equals(role)) {
                    expertIds.add(member.getPersonId());
                } else {
                    personIds.add(member.getPersonId());
                }
            }
            members.add(new EmergencyCommandOrg.FieldMember(seatIndex, role, member.getPersonId(), member.getPostName()));
        }
        Map<Long, String> personNames = names(personIds);
        Set<Long> missing = new LinkedHashSet<>(personIds);
        missing.removeAll(personNames.keySet());
        if (!missing.isEmpty()) {
            throw new ServiceException(400, "用户目录里没有这些人员：" + missing);
        }
        Map<Long, String> expertNames = expertNames(expertIds);
        missing = new LinkedHashSet<>(expertIds);
        missing.removeAll(expertNames.keySet());
        if (!missing.isEmpty()) {
            throw new ServiceException(400, "专家库里没有这些人员：" + missing);
        }
        personNames.putAll(expertNames);
        List<EmergencyCommandOrg.FieldMember> fresh = EmergencyCommandOrg.newlyAssignedUsers(
                field(event, EmergencyCommandFields.COMMAND_ORG), level, members);
        JSONObject next = EmergencyCommandOrg.writeFieldGroup(field(event, EmergencyCommandFields.COMMAND_ORG), members);
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("commandOrg", next);
        inputs.put("roster", fieldRoster(members, personNames));
        records.runOperation(EmergencyCommandFields.EVENT_CATALOG, event.getId(), OP_ASSIGN_FIELD, inputs);
        notifyFieldGroup(event, fresh);
    }

    /**
     * 把这次新加的组织架构人员交给通知服务。
     * 内容是这起事件、现场工作组和这一位担任的职务。发不出去只记下来，不撤回已经写上的指派。
     */
    private void notifyFieldGroup(EntityRespDTO event, List<EmergencyCommandOrg.FieldMember> fresh) {
        if (fresh == null || fresh.isEmpty()) {
            return;
        }
        String eventName = RecordFields.name(event) == null ? "" : RecordFields.name(event);
        NoticeDispatchReqDTO req = new NoticeDispatchReqDTO();
        req.setNoticeCode(FIELD_GROUP_NOTICE);
        List<NoticeRecipientDTO> recipients = new ArrayList<>();
        for (EmergencyCommandOrg.FieldMember member : fresh) {
            NoticeRecipientDTO recipient = new NoticeRecipientDTO();
            recipient.setUserId(member.personId());
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("eventName", eventName);
            params.put("role", member.role() == null ? "" : member.role());
            recipient.setTemplateParams(params);
            recipients.add(recipient);
        }
        req.setRecipients(recipients);
        try {
            List<NoticeDispatchRespDTO> results = noticeDispatchApi.dispatch(req).getCheckedData();
            if (results == null) {
                return;
            }
            for (NoticeDispatchRespDTO result : results) {
                if (result != null && !result.isSent()) {
                    log.warn("现场工作组已写入，通知没有发出。人员 {}，方式 {}，原因 {}",
                            result.getUserId(), result.getChannel(), result.getReason());
                }
            }
        } catch (RuntimeException ex) {
            log.warn("现场工作组已写入，通知没有发出", ex);
        }
    }

    /** 职务管理里「现场工作组」这个节点的职务。键是职务名，值是能不能加多条。 */
    private Map<String, Boolean> fieldDutyRepeatable() {
        Map<String, Boolean> repeatable = new LinkedHashMap<>();
        for (EmergencyCommandNodeDutyRespVO node : nodeDuties.list()) {
            if (node == null || !FIELD_GROUP.equals(text(node.getName())) || node.getDuties() == null) {
                continue;
            }
            for (EmergencyCommandNodeDutyRespVO.Duty duty : node.getDuties()) {
                if (duty != null && StringUtils.hasText(duty.getName())) {
                    repeatable.put(duty.getName().trim(), Boolean.TRUE.equals(duty.getRepeatable()));
                }
            }
        }
        if (repeatable.isEmpty()) {
            throw new ServiceException(400, "现场工作组还没有职务");
        }
        return repeatable;
    }

    private static EmergencyCommandOrgGroupRespVO fieldGroup(List<EmergencyCommandOrgGroupRespVO> groups) {
        if (groups == null) {
            return null;
        }
        for (EmergencyCommandOrgGroupRespVO group : groups) {
            if (FIELD_GROUP.equals(text(group.getName()))) {
                return group;
            }
        }
        return null;
    }

    /** 脉络用的名单。没选人的职务不写。 */
    private static String fieldRoster(List<EmergencyCommandOrg.FieldMember> members, Map<Long, String> personNames) {
        List<String> lines = new ArrayList<>();
        for (EmergencyCommandOrg.FieldMember member : members) {
            if (member.personId() == null) {
                continue;
            }
            lines.add(FIELD_GROUP + " " + member.role() + "：" + text(personNames.get(member.personId())));
        }
        return String.join("\n", lines);
    }

    /** 按姓名搜用户目录里启用的人。关键字为空时不搜，返回空列表。 */
    public List<EmergencyCommandOrgPersonRespVO> searchPeople(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }
        List<EmergencyCommandOrgPersonRespVO> people = new ArrayList<>();
        for (EntityRespDTO row : records.searchEnabled(EmergencyCommandFields.USER_CATALOG, keyword.trim(), SEARCH_PAGE_SIZE)) {
            EmergencyCommandOrgPersonRespVO person = new EmergencyCommandOrgPersonRespVO();
            person.setId(String.valueOf(row.getId()));
            person.setName(text(RecordFields.name(row)));
            people.add(person);
        }
        return people;
    }

    /**
     * 场站所在组织往上，第一家设成公司的节点。
     * 没有场站或走不到公司时为空，指挥图上的职务就不带人。
     */
    private Long companyId(EntityRespDTO event) {
        Long facilityId = FacilityOwningFieldCodes.extractId(field(event, FacilityOwningFieldCodes.FIELD_CODE));
        if (facilityId == null) {
            return null;
        }
        EntityRespDTO facility = records.get(facilityId, FACILITY_CATALOG);
        if (facility == null) {
            return null;
        }
        Map<Long, String> levels = orgLevels.byOrganization();
        Long orgId = FacilityOwningFieldCodes.extractId(field(facility, "organization_id"));
        for (int step = 0; step < ORG_WALK_LIMIT && orgId != null; step++) {
            EntityRespDTO org = records.get(orgId, ORGANIZATION_CATALOG);
            if (org == null || org.getId() == null) {
                return null;
            }
            if (EmergencyOrgLevels.COMPANY.equals(EmergencyOrgLevels.canonical(levels.get(org.getId())))) {
                return org.getId();
            }
            orgId = FacilityOwningFieldCodes.extractId(field(org, "parentId"));
        }
        return null;
    }

    /**
     * 用户目录里的姓名和手机，登录账号上的邮箱。
     * 现场工作组的专家编号属于专家库，不在用户目录里，不能拿去问用户目录。
     * 目录里没有这个人时姓名空着，由展示写成「人员不存在」。缺一个人不能让整页事件打不开。
     */
    private Map<Long, EmergencyCommandOrg.Contact> contacts(Set<Long> ids) {
        Map<Long, EmergencyCommandOrg.Contact> contacts = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return contacts;
        }
        Map<Long, EntityRespDTO> catalog = new LinkedHashMap<>();
        for (EntityRespDTO row : records.listByIds(EmergencyCommandFields.USER_CATALOG, ids)) {
            if (row.getId() != null) {
                catalog.put(row.getId(), row);
            }
        }
        Map<Long, AdminUserRespDTO> accounts = new LinkedHashMap<>();
        if (!catalog.isEmpty()) {
            List<AdminUserRespDTO> users = adminUserApi.getUserList(catalog.keySet()).getCheckedData();
            if (users != null) {
                for (AdminUserRespDTO user : users) {
                    accounts.put(user.getId(), user);
                }
            }
        }
        for (Long id : ids) {
            EntityRespDTO row = catalog.get(id);
            AdminUserRespDTO account = accounts.get(id);
            String mobile = row == null ? "" : text(field(row, "mobile"));
            if (mobile.isEmpty() && account != null) {
                mobile = text(account.getMobile());
            }
            contacts.put(id, new EmergencyCommandOrg.Contact(
                    row == null ? "" : text(RecordFields.name(row)),
                    mobile,
                    account == null ? "" : text(account.getEmail())));
        }
        return contacts;
    }

    /** 专家库里这些编号的姓名。现场工作组的专家不走用户目录。 */
    private Map<Long, String> expertNames(Set<Long> ids) {
        Map<Long, String> names = new LinkedHashMap<>();
        if (ids == null || ids.isEmpty()) {
            return names;
        }
        for (EntityRespDTO row : records.listByIds(EmergencyCommandFields.EXPERT_CATALOG, ids)) {
            if (row.getId() != null) {
                names.put(row.getId(), text(RecordFields.name(row)));
            }
        }
        return names;
    }

    /** 指挥图上担任专家的人，用专家库里的姓名。用户目录里同号的人不会顶上。 */
    private void mergeExpertContacts(Object snapshot, String level, Map<Long, EmergencyCommandOrg.Contact> contacts) {
        for (Map.Entry<Long, String> entry : expertNames(EmergencyCommandOrg.expertAssigneeIds(snapshot, level)).entrySet()) {
            contacts.put(entry.getKey(), new EmergencyCommandOrg.Contact(entry.getValue(), "", ""));
        }
    }

    private Map<Long, String> names(Set<Long> ids) {
        Map<Long, String> names = new LinkedHashMap<>();
        for (EntityRespDTO row : records.listByIds(EmergencyCommandFields.USER_CATALOG, ids)) {
            names.put(row.getId(), text(RecordFields.name(row)));
        }
        return names;
    }

    /** 响应中或后期处置才能指派现场工作组。结案和还没启动都拒绝。 */
    private void assertAssignable(EntityRespDTO event) {
        if (EmergencyCommandFields.STATUS_CLOSED.equals(text(field(event, EmergencyCommandFields.EVENT_STATUS)))) {
            throw new ServiceException(400, "这起事件已经结案");
        }
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        if (!EmergencyCommandFields.STATUS_RESPONDING.equals(status)
                && !EmergencyCommandFields.STATUS_AFTERMATH.equals(status)) {
            throw new ServiceException(400, "启动应急响应后才能指派现场工作组");
        }
    }

    /** 和指挥页同一档：事件上的响应等级。没分等级时用预案里那一档的编码。 */
    private String commandLevel(EntityRespDTO event) {
        String level = text(field(event, EmergencyCommandFields.RESPONSE_LEVEL));
        if (StringUtils.hasText(level)) {
            return level;
        }
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        if (!StringUtils.hasText(planId)) {
            return "";
        }
        try {
            EntityRespDTO plan = records.get(Long.valueOf(planId), EmergencyCommandFields.PLAN_CATALOG);
            return EmergencyCommandSteps.ungradedResponseKey(field(plan, EmergencyCommandFields.STEP_TREE));
        } catch (NumberFormatException e) {
            return "";
        }
    }

    /** 有场站时用人从这里往上读。管线事件这一项是空的。 */
    private static Long facilityOf(EntityRespDTO event) {
        return event == null ? null : FacilityOwningFieldCodes.extractId(field(event, FacilityOwningFieldCodes.FIELD_CODE));
    }

    /** 没有场站时，用人从管线段的所属组织往上读。 */
    private static Long pipelineOf(EntityRespDTO event) {
        return event == null ? null : FacilityOwningFieldCodes.extractId(field(event, EmergencyCommandFields.PIPELINE_SEGMENT));
    }

    private EntityRespDTO requireEvent(String eventId) {
        Long id;
        try {
            id = Long.valueOf(text(eventId));
        } catch (NumberFormatException e) {
            throw new ServiceException(400, "事件编号不正确");
        }
        records.assertVisible(EmergencyCommandFields.EVENT_CATALOG, id);
        EntityRespDTO event = records.get(id, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            throw new ServiceException(404, "应急事件不存在");
        }
        return event;
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
