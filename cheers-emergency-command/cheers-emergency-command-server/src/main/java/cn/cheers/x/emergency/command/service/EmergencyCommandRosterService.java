package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgPersonRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandRosterSaveReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandRosterSeatRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandRosterUnitRespVO;
import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.DutyPostUserRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.DutyPostBriefDTO;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.DutyPostHolderDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import cn.cheers.x.framework.common.exception.ServiceException;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 应急指挥机构配置里的 A/B 岗。
 *
 * <p>管什么：集团、公司和所属单位按预案，给这个单位的每个部门选 A 岗职务和 B 岗职务。
 * 可选的职务只来自这个部门已经建好的职务。人从该职务的任职读取，这一页不选人。
 * 这一级来自机构层级里用户给这个节点设的级别。没设级别的节点不在这里选职务。
 * <p>不管什么：不改预案，不改职务任职，不把各预案合成一套，不在打开时补空行。
 * 写成总经理、党委书记这种具体职务的格子不从这里取人。
 * <p>禁止：按预案原文决定列出哪些部门。把负责人并进主要负责人。用其他单位的职务。
 */
@Service
public class EmergencyCommandRosterService {

    static final String CATALOG = "emergency_command_roster";
    static final String MODEL = "MODEL-emergency-command-roster";
    static final String ORGANIZATION = "organization";
    static final String FACILITY = "facility";
    static final String PIPELINE = "pipeline";
    static final String DEPARTMENT = "department";
    static final String DUTY_POST = "duty_post";
    static final String USER = "user_account";

    static final String FIELD_GROUP = "现场工作组";
    private static final int PAGE_SIZE = 200;

    @Resource
    private DynamicRecordGateway records;
    @Resource
    private EmergencyOrgLevelService orgLevels;
    @Resource
    private DutyPostUserRpcApi dutyPosts;

    /** 已经设过机构层级的组织，以及全部场站。没设级别的组织不在这里配人。 */
    public List<EmergencyCommandRosterUnitRespVO> units() {
        List<EmergencyCommandRosterUnitRespVO> units = new ArrayList<>();
        Map<Long, String> levels = orgLevels.byOrganization();
        for (EntityRespDTO org : records.listAll(ORGANIZATION)) {
            if (org.getId() == null) {
                continue;
            }
            String tier = EmergencyOrgLevels.canonical(levels.get(org.getId()));
            if (!tier.isEmpty()) {
                units.add(unit(ORGANIZATION, org.getId(), nameOf(org), tier));
            }
        }
        for (EntityRespDTO facility : records.listAll(FACILITY)) {
            units.add(unit(FACILITY, facility.getId(), nameOf(facility), "场站"));
        }
        return units;
    }

    /**
     * 这个单位在每一份预案里的部门。部门是这个单位组织机构里的全部部门，不按预案筛。
     * 每个部门列出已经建好的职务。A 岗、B 岗是已经选中的职务，旁边是该职务的任职人。
     * 还没选职务时职务空着。职务上没有任职人时姓名空着。没设机构层级的单位不列。
     */
    public List<EmergencyCommandRosterSeatRespVO> board(String registry, Long unitId) {
        requireUnit(registry, unitId);
        List<EmergencyCommandRosterSeatRespVO> seats = new ArrayList<>();
        if (tierOfUnit(registry, unitId).isEmpty() || !ORGANIZATION.equals(registry)) {
            return seats;
        }
        List<EntityRespDTO> departments = new ArrayList<>(pageEquals(DEPARTMENT, Map.of("organization_id", unitId)));
        departments.sort(Comparator.comparing(EmergencyCommandRosterService::nameOf));
        List<Long> departmentIds = new ArrayList<>();
        for (EntityRespDTO department : departments) {
            if (department.getId() != null && !nameOf(department).isEmpty()) {
                departmentIds.add(department.getId());
            }
        }
        Map<Long, List<EmergencyCommandRosterSeatRespVO.DutyChoice>> duties = dutiesOf(departmentIds);
        Map<String, EntityRespDTO> saved = index(rowsOf(registry, unitId));
        Map<Long, List<String>> holders = holderNames(selectedPosts(saved, duties));
        for (EntityRespDTO plan : records.listAll(EmergencyCommandFields.PLAN_CATALOG)) {
            if (plan.getId() == null) {
                continue;
            }
            for (EntityRespDTO department : departments) {
                if (department.getId() == null || nameOf(department).isEmpty()) {
                    continue;
                }
                seats.add(filled(
                        plan.getId(),
                        nameOf(plan),
                        department,
                        duties.getOrDefault(department.getId(), List.of()),
                        saved.get(plan.getId() + "\n" + nameOf(department)),
                        holders));
            }
        }
        return seats;
    }

    /**
     * 这一家所属单位、这一份预案里，各部门已经选好的主要负责人职务。
     * 指挥图上「所属单位应急领导小组」用这些职务当成员。任职人是该职务当时的人。
     * 还没选主要负责人，或这个职务已经不在该部门里时，这一行不出现。不读负责人那一岗。
     */
    public List<UnitManagerPost> unitManagerPosts(Long unitId, Long planId) {
        if (unitId == null || planId == null || tierOfUnit(ORGANIZATION, unitId).isEmpty()) {
            return List.of();
        }
        List<EntityRespDTO> departments = new ArrayList<>(pageEquals(DEPARTMENT, Map.of("organization_id", unitId)));
        Map<String, Long> departmentIds = new LinkedHashMap<>();
        List<Long> ids = new ArrayList<>();
        for (EntityRespDTO department : departments) {
            if (department.getId() == null || nameOf(department).isEmpty()) {
                continue;
            }
            departmentIds.put(nameOf(department), department.getId());
            ids.add(department.getId());
        }
        Map<Long, List<EmergencyCommandRosterSeatRespVO.DutyChoice>> duties = dutiesOf(ids);
        List<EntityRespDTO> matched = new ArrayList<>();
        for (EntityRespDTO row : rowsOf(ORGANIZATION, unitId)) {
            if (!planId.equals(personId(row, "plan_id")) || personId(row, "post_a_id") == null) {
                continue;
            }
            String department = text(row, "department_name");
            if (department.isEmpty() || !departmentIds.containsKey(department)) {
                continue;
            }
            matched.add(row);
        }
        matched.sort(Comparator.comparing(row -> text(row, "department_name")));
        Set<Long> postIds = new LinkedHashSet<>();
        for (EntityRespDTO row : matched) {
            Long departmentId = departmentIds.get(text(row, "department_name"));
            Long postId = personId(row, "post_a_id");
            if (dutyName(duties.get(departmentId), postId).isEmpty()) {
                continue;
            }
            postIds.add(postId);
        }
        Map<Long, List<Long>> holders = holderIds(postIds);
        List<UnitManagerPost> posts = new ArrayList<>();
        for (EntityRespDTO row : matched) {
            Long departmentId = departmentIds.get(text(row, "department_name"));
            Long postId = personId(row, "post_a_id");
            String postName = dutyName(duties.get(departmentId), postId);
            if (postName.isEmpty()) {
                continue;
            }
            posts.add(new UnitManagerPost(
                    text(row, "department_name"),
                    postName,
                    List.copyOf(holders.getOrDefault(postId, List.of()))));
        }
        return posts;
    }

    /** 这个职务还在该部门的职务名单里时，返回职务名称。不在时为空。 */
    private static String dutyName(List<EmergencyCommandRosterSeatRespVO.DutyChoice> duties, Long postId) {
        if (postId == null || duties == null) {
            return "";
        }
        for (EmergencyCommandRosterSeatRespVO.DutyChoice duty : duties) {
            if (postId.equals(duty.getId()) && duty.getName() != null && !duty.getName().isBlank()) {
                return duty.getName().trim();
            }
        }
        return "";
    }

    /**
     * 所属单位应急领导小组的一名成员。
     * 部门是人员配置里的部门。职务是这一份预案里该部门选的主要负责人。任职人可以是空的。
     */
    public record UnitManagerPost(String departmentName, String postName, List<Long> holderIds) {
    }

    /**
     * 按系统部门名称分组的人。人员分配页不再用这份名单选人，选人走组织架构窗口。
     * 现场工作组不是部门，给出这座场站或这个所属单位下各部门的人，键是「现场工作组」。
     */
    public Map<String, List<EmergencyCommandOrgPersonRespVO>> departmentPeople(String registry, Long unitId) {
        requireUnit(registry, unitId);
        String tier = tierOfUnit(registry, unitId);
        Map<String, List<EmergencyCommandOrgPersonRespVO>> grouped = new LinkedHashMap<>();
        if (!tier.isEmpty()) {
            for (EntityRespDTO department : pageEquals(DEPARTMENT, Map.of("organization_id", unitId))) {
                String name = nameOf(department);
                if (name.isEmpty() || department.getId() == null) {
                    continue;
                }
                grouped.computeIfAbsent(name, key -> new ArrayList<>())
                        .addAll(peopleOfDepartment(department.getId()));
            }
        } else {
            grouped.put(FIELD_GROUP, peopleOfFieldUnit(registry, unitId));
        }
        for (List<EmergencyCommandOrgPersonRespVO> people : grouped.values()) {
            dedupePeople(people);
            people.sort(Comparator.comparing(person -> person.getName() == null ? "" : person.getName()));
        }
        return grouped;
    }

    /** 这座场站各部门的人。所属单位则是它下面各座场站各部门的人。 */
    private List<EmergencyCommandOrgPersonRespVO> peopleOfFieldUnit(String registry, Long unitId) {
        List<EmergencyCommandOrgPersonRespVO> people = new ArrayList<>();
        if (FACILITY.equals(registry)) {
            for (EntityRespDTO department : pageEquals(DEPARTMENT, Map.of("facility_id", unitId))) {
                if (department.getId() != null) {
                    people.addAll(peopleOfDepartment(department.getId()));
                }
            }
            return people;
        }
        for (EntityRespDTO facility : pageEquals(FACILITY, Map.of("organization_id", unitId))) {
            if (facility.getId() == null) {
                continue;
            }
            for (EntityRespDTO department : pageEquals(DEPARTMENT, Map.of("facility_id", facility.getId()))) {
                if (department.getId() != null) {
                    people.addAll(peopleOfDepartment(department.getId()));
                }
            }
        }
        return people;
    }

    /** 人员目录里所属部门是这一条的人。 */
    private List<EmergencyCommandOrgPersonRespVO> peopleOfDepartment(Long departmentId) {
        List<EmergencyCommandOrgPersonRespVO> people = new ArrayList<>();
        for (EntityRespDTO user : pageEquals(USER, Map.of("department_id", departmentId))) {
            if (user.getId() == null) {
                continue;
            }
            EmergencyCommandOrgPersonRespVO person = new EmergencyCommandOrgPersonRespVO();
            person.setId(String.valueOf(user.getId()));
            person.setName(nameOf(user));
            people.add(person);
        }
        return people;
    }

    private List<EntityRespDTO> pageEquals(String catalog, Map<String, Object> equals) {
        List<EntityRespDTO> rows = new ArrayList<>();
        int pageNo = 1;
        long total = Long.MAX_VALUE;
        while ((long) (pageNo - 1) * PAGE_SIZE < total) {
            PageResult<EntityRespDTO> page = records.pageByFields(catalog, equals, pageNo, PAGE_SIZE);
            List<EntityRespDTO> list = page == null || page.getList() == null ? List.of() : page.getList();
            rows.addAll(list);
            total = page == null || page.getTotal() == null ? rows.size() : page.getTotal();
            if (list.size() < PAGE_SIZE) {
                break;
            }
            pageNo++;
        }
        return rows;
    }

    private static void dedupePeople(List<EmergencyCommandOrgPersonRespVO> people) {
        Set<String> seen = new LinkedHashSet<>();
        people.removeIf(person -> person.getId() == null || !seen.add(person.getId()));
    }

    /**
     * 保存这个部门在这一份预案里的 A 岗和 B 岗。记下的是职务编号。
     * 两个都空时删除已有行。还没有行且两个都空时不写。
     * 职务必须是这个部门已经建好的。旧的人员编号在这次保存时清掉。
     */
    public void save(EmergencyCommandRosterSaveReqVO req) {
        requireUnit(req.getRegistry(), req.getUnitId());
        if (req.getPlanId() == null || req.getDepartmentId() == null) {
            throw new ServiceException(400, "请选择部门和预案");
        }
        EntityRespDTO department = records.get(req.getDepartmentId(), DEPARTMENT);
        String departmentName = nameOf(department);
        Long owner = department == null ? null : personId(department, "organization_id");
        if (departmentName.isEmpty() || !req.getUnitId().equals(owner)) {
            throw new ServiceException(400, "这个部门不属于这个单位");
        }
        if (req.getDepartmentName() != null && !departmentName.equals(req.getDepartmentName().trim())) {
            throw new ServiceException(400, "部门名称对不上");
        }
        requireDutyOnDepartment(req.getPostAId(), department.getId());
        requireDutyOnDepartment(req.getPostBId(), department.getId());
        EntityRespDTO existing = index(rowsOf(req.getRegistry(), req.getUnitId())).get(req.getPlanId() + "\n" + departmentName);
        if (req.getPostAId() == null && req.getPostBId() == null) {
            if (existing != null) {
                records.delete(existing.getId(), CATALOG);
            }
            return;
        }
        Map<String, Object> base = new LinkedHashMap<>();
        base.put("unit_registry", req.getRegistry().trim());
        base.put("unit_id", String.valueOf(req.getUnitId()));
        base.put("plan_id", String.valueOf(req.getPlanId()));
        base.put("department_id", String.valueOf(department.getId()));
        base.put("department_name", departmentName);
        base.put("post_a_id", req.getPostAId() == null ? null : String.valueOf(req.getPostAId()));
        base.put("post_b_id", req.getPostBId() == null ? null : String.valueOf(req.getPostBId()));
        base.put("supervising_leader_id", null);
        base.put("manager_id", null);
        base.put("deputy_manager_id", null);
        String name = rowName(req.getUnitId(), req.getPlanId(), departmentName);
        if (existing == null) {
            records.create(CATALOG, MODEL, name, Map.of(), base);
            return;
        }
        records.update(existing.getId(), CATALOG, name, Map.of(), base);
    }

    /**
     * 这起事件要带出的人。集团、公司、所属单位各读所属组织往上、机构层级里设成这一级的节点。都按这一份预案。
     * 有场站时从场站的所属组织往上。没有场站、有管线段时，从管线段的所属组织往上。两栏都有时只认场站。
     * 没设级别的节点不算。另一份预案的人不拿过来。
     * 写主要负责人的格子用 A 岗所选职务的任职人。写负责人的格子用 B 岗。写分管领导的格子不从这里取人。
     * 往上没有这一级，或这一级这个部门没选职务，或职务上没有任职人，这一格没有人。
     * 禁止拿其他单位已经选过的人来填。
     */
    public Map<String, List<Long>> pairs(Long facilityId, Long pipelineSegmentId, Long planId) {
        Map<String, List<Long>> pairs = new LinkedHashMap<>();
        Long orgId = startOrganization(facilityId, pipelineSegmentId);
        if (orgId == null || planId == null) {
            return pairs;
        }
        Map<String, String> departmentLayer = departmentLayers(records.get(planId, EmergencyCommandFields.PLAN_CATALOG));
        Map<String, Long> orgs = orgsAbove(orgId);
        List<EntityRespDTO> matched = new ArrayList<>();
        for (Map.Entry<String, Long> org : orgs.entrySet()) {
            for (EntityRespDTO row : rowsOf(ORGANIZATION, org.getValue())) {
                String layer = departmentLayer.get(text(row, "department_name"));
                if (org.getKey().equals(layer) && planId.equals(personId(row, "plan_id"))) {
                    matched.add(row);
                }
            }
        }
        Map<Long, List<Long>> holders = holderIds(selectedPosts(matched));
        for (EntityRespDTO row : matched) {
            putDepartment(pairs, row, holders);
        }
        return pairs;
    }

    private EmergencyCommandRosterSeatRespVO filled(
            Long planId,
            String planName,
            EntityRespDTO department,
            List<EmergencyCommandRosterSeatRespVO.DutyChoice> duties,
            EntityRespDTO stored,
            Map<Long, List<String>> holders) {
        EmergencyCommandRosterSeatRespVO row = new EmergencyCommandRosterSeatRespVO();
        row.setPlanId(planId);
        row.setPlanName(planName);
        row.setDepartmentId(department.getId());
        row.setDepartmentName(nameOf(department));
        row.setDuties(duties);
        if (stored == null) {
            return row;
        }
        row.setId(stored.getId());
        applyPost(row, true, personId(stored, "post_a_id"), duties, holders);
        applyPost(row, false, personId(stored, "post_b_id"), duties, holders);
        return row;
    }

    /** 所选职务还在这个部门里才显示。职务已经不在时这一岗空着，不沿用旧的人员编号。 */
    private static void applyPost(
            EmergencyCommandRosterSeatRespVO row,
            boolean primary,
            Long postId,
            List<EmergencyCommandRosterSeatRespVO.DutyChoice> duties,
            Map<Long, List<String>> holders) {
        if (postId == null) {
            return;
        }
        String name = "";
        for (EmergencyCommandRosterSeatRespVO.DutyChoice duty : duties) {
            if (postId.equals(duty.getId())) {
                name = duty.getName() == null ? "" : duty.getName();
            }
        }
        if (name.isEmpty()) {
            return;
        }
        String people = String.join("、", holders.getOrDefault(postId, List.of()));
        if (primary) {
            row.setPostAId(postId);
            row.setPostAName(name);
            row.setPostAHolders(people);
            return;
        }
        row.setPostBId(postId);
        row.setPostBName(name);
        row.setPostBHolders(people);
    }

    /** 这一家组织的配人级别。场站没有自己的一级。没设机构层级就是空。 */
    private String tierOfUnit(String registry, Long unitId) {
        if (FACILITY.equals(registry) || unitId == null) {
            return "";
        }
        return EmergencyOrgLevels.canonical(orgLevels.byOrganization().get(unitId));
    }

    /**
     * 这一框用哪一级的人。框上写了就用，现场工作组写了所属公司就按所属单位。
     * 没写就看父框。名称是现场工作组、自己和父框都没写级别时，按公司。一路都没写就是空，这一框的部门不出现。
     * 预案上原来写的省公司按公司读。
     */
    static String tierOf(EmergencyCommandOrg.Group group, Map<String, EmergencyCommandOrg.Group> byId) {
        String id = group == null ? "" : text(group.id());
        for (int step = 0; step < 12 && !id.isEmpty(); step++) {
            EmergencyCommandOrg.Group node = byId.get(id);
            if (node == null) {
                break;
            }
            String tier = EmergencyOrgLevels.canonical(text(node.orgTier()));
            if (!tier.isEmpty()) {
                return tier;
            }
            if (FIELD_GROUP.equals(text(node.name()))) {
                return EmergencyOrgLevels.COMPANY;
            }
            id = text(node.parentId());
        }
        return "";
    }

    /** 这份预案里每个部门属于集团、公司还是所属单位。框上没标明的部门不列入。 */
    private static Map<String, String> departmentLayers(EntityRespDTO plan) {
        Map<String, String> layers = new LinkedHashMap<>();
        List<EmergencyCommandOrg.Group> groups = EmergencyCommandOrg.parseTemplate(field(plan, "command_org_template"));
        Map<String, EmergencyCommandOrg.Group> byId = groupsById(groups);
        for (EmergencyCommandOrg.Group group : groups) {
            if (FIELD_GROUP.equals(text(group.name())) || group.seats() == null) {
                continue;
            }
            String layer = tierOf(group, byId);
            for (EmergencyCommandOrg.Seat seat : group.seats()) {
                if (EmergencyCommandOrg.isNamedDuty(seat.dutyCode())) {
                    continue;
                }
                String department = seat.departmentName() == null ? "" : seat.departmentName().trim();
                if (!department.isEmpty() && !layer.isEmpty()) {
                    layers.putIfAbsent(department, layer);
                }
            }
        }
        return layers;
    }

    private static Map<String, EmergencyCommandOrg.Group> groupsById(List<EmergencyCommandOrg.Group> groups) {
        Map<String, EmergencyCommandOrg.Group> byId = new LinkedHashMap<>();
        for (EmergencyCommandOrg.Group group : groups) {
            String id = text(group.id());
            if (!id.isEmpty()) {
                byId.put(id, group);
            }
        }
        return byId;
    }

    /**
     * 从场站或管线段往上，机构层级里标成这一级的组织。
     * 有场站时只认场站。没有这一级就返回空，不另找一家。
     */
    public Long organizationAt(Long facilityId, Long pipelineSegmentId, String tier) {
        Long start = startOrganization(facilityId, pipelineSegmentId);
        if (start == null) {
            return null;
        }
        String wanted = EmergencyOrgLevels.canonical(tier);
        if (wanted.isEmpty()) {
            return null;
        }
        return orgsAbove(start).get(wanted);
    }

    /**
     * 从哪一个组织开始往上找人。
     * 有场站时用场站已经写下的所属组织。没有场站时用管线段已经写下的所属组织。
     * 两栏都传来时只认场站。所属组织空着就返回空，不另编一家。
     */
    private Long startOrganization(Long facilityId, Long pipelineSegmentId) {
        if (facilityId != null) {
            EntityRespDTO facility = records.get(facilityId, FACILITY);
            return facility == null ? null : FacilityOwningFieldCodes.extractId(field(facility, "organization_id"));
        }
        if (pipelineSegmentId == null) {
            return null;
        }
        EntityRespDTO segment = records.get(pipelineSegmentId, PIPELINE);
        return segment == null ? null : FacilityOwningFieldCodes.extractId(field(segment, "organization_id"));
    }

    /** 所属组织往上。每一级用机构层级里设好的那一家，更近的优先。没设级别的跳过。 */
    private Map<String, Long> orgsAbove(Long orgId) {
        List<EmergencyOrgLevels.Mark> upward = new ArrayList<>();
        Map<Long, String> levels = orgLevels.byOrganization();
        for (int step = 0; step < 8 && orgId != null; step++) {
            EntityRespDTO org = records.get(orgId, ORGANIZATION);
            if (org == null || org.getId() == null) {
                break;
            }
            upward.add(new EmergencyOrgLevels.Mark(org.getId(), levels.get(org.getId())));
            orgId = FacilityOwningFieldCodes.extractId(field(org, "parentId"));
        }
        return EmergencyOrgLevels.nearest(upward);
    }

    /**
     * 写主要负责人的格子对 A 岗，写负责人的格子对 B 岗。
     * 分管领导不从这里取人。职务上没有任职人时这一格不加。
     */
    private static void putDepartment(Map<String, List<Long>> pairs, EntityRespDTO row, Map<Long, List<Long>> holders) {
        String department = text(row, "department_name");
        if (department.isEmpty() || FIELD_GROUP.equals(department)) {
            return;
        }
        List<Long> primary = holders.get(personId(row, "post_a_id"));
        List<Long> backup = holders.get(personId(row, "post_b_id"));
        if (primary != null && !primary.isEmpty()) {
            pairs.put(EmergencyCommandOrg.rosterKey(department, "manager"), primary);
        }
        if (backup != null && !backup.isEmpty()) {
            pairs.put(EmergencyCommandOrg.rosterKey(department, "deputy"), backup);
        }
    }

    /** 这个部门上的职务。部门列表为空时不请求。 */
    private Map<Long, List<EmergencyCommandRosterSeatRespVO.DutyChoice>> dutiesOf(List<Long> departmentIds) {
        Map<Long, List<EmergencyCommandRosterSeatRespVO.DutyChoice>> grouped = new LinkedHashMap<>();
        if (departmentIds.isEmpty()) {
            return grouped;
        }
        CommonResult<List<DutyPostBriefDTO>> result = dutyPosts.listPostsOnDepartments(departmentIds);
        List<DutyPostBriefDTO> posts = result == null ? List.of() : result.getCheckedData();
        for (DutyPostBriefDTO post : posts == null ? List.<DutyPostBriefDTO>of() : posts) {
            if (post.getDutyPostId() == null || post.getDepartmentId() == null || text(post.getName()).isEmpty()) {
                continue;
            }
            EmergencyCommandRosterSeatRespVO.DutyChoice choice = new EmergencyCommandRosterSeatRespVO.DutyChoice();
            choice.setId(post.getDutyPostId());
            choice.setName(post.getName().trim());
            grouped.computeIfAbsent(post.getDepartmentId(), key -> new ArrayList<>()).add(choice);
        }
        return grouped;
    }

    /** 已经选中、并且还在该部门职务名单里的职务。不在名单里的不拿去查人。 */
    private static Set<Long> selectedPosts(
            Map<String, EntityRespDTO> saved, Map<Long, List<EmergencyCommandRosterSeatRespVO.DutyChoice>> duties) {
        Set<Long> known = new LinkedHashSet<>();
        for (List<EmergencyCommandRosterSeatRespVO.DutyChoice> choices : duties.values()) {
            for (EmergencyCommandRosterSeatRespVO.DutyChoice choice : choices) {
                known.add(choice.getId());
            }
        }
        Set<Long> selected = new LinkedHashSet<>();
        for (EntityRespDTO row : saved.values()) {
            addIfKnown(selected, known, personId(row, "post_a_id"));
            addIfKnown(selected, known, personId(row, "post_b_id"));
        }
        return selected;
    }

    private static Set<Long> selectedPosts(List<EntityRespDTO> rows) {
        Set<Long> selected = new LinkedHashSet<>();
        for (EntityRespDTO row : rows) {
            Long primary = personId(row, "post_a_id");
            Long backup = personId(row, "post_b_id");
            if (primary != null) {
                selected.add(primary);
            }
            if (backup != null) {
                selected.add(backup);
            }
        }
        return selected;
    }

    private static void addIfKnown(Set<Long> selected, Set<Long> known, Long postId) {
        if (postId != null && known.contains(postId)) {
            selected.add(postId);
        }
    }

    /** 职务编号到任职人姓名。没有任职人的职务不出现。 */
    private Map<Long, List<String>> holderNames(Set<Long> postIds) {
        Map<Long, List<String>> names = new LinkedHashMap<>();
        for (DutyPostHolderDTO holder : holdersOf(postIds)) {
            if (holder.getDutyPostId() == null || holder.getUserId() == null) {
                continue;
            }
            String name = text(holder.getUserName());
            names.computeIfAbsent(holder.getDutyPostId(), key -> new ArrayList<>())
                    .add(name.isEmpty() ? "人员不存在" : name);
        }
        return names;
    }

    /** 职务编号到任职人编号。同一人只留一次，任命在前的在前。 */
    private Map<Long, List<Long>> holderIds(Set<Long> postIds) {
        Map<Long, List<Long>> ids = new LinkedHashMap<>();
        for (DutyPostHolderDTO holder : holdersOf(postIds)) {
            if (holder.getDutyPostId() == null || holder.getUserId() == null) {
                continue;
            }
            List<Long> people = ids.computeIfAbsent(holder.getDutyPostId(), key -> new ArrayList<>());
            if (!people.contains(holder.getUserId())) {
                people.add(holder.getUserId());
            }
        }
        return ids;
    }

    private List<DutyPostHolderDTO> holdersOf(Set<Long> postIds) {
        if (postIds.isEmpty()) {
            return List.of();
        }
        CommonResult<List<DutyPostHolderDTO>> result = dutyPosts.listHoldersByDutyPostIds(new ArrayList<>(postIds));
        List<DutyPostHolderDTO> rows = result == null ? null : result.getCheckedData();
        return rows == null ? List.of() : rows;
    }

    /** 所选职务必须挂在这个部门上。空着表示这一岗不选。 */
    private void requireDutyOnDepartment(Long postId, Long departmentId) {
        if (postId == null) {
            return;
        }
        EntityRespDTO post = records.get(postId, DUTY_POST);
        String registry = text(post, "managementUnitRegistry");
        Long unit = personId(post, "managementUnitId");
        if (post == null || !"department".equals(registry) || !departmentId.equals(unit)) {
            throw new ServiceException(400, "这个职务不是这个部门的");
        }
    }

    private Map<String, EntityRespDTO> index(List<EntityRespDTO> rows) {
        Map<String, EntityRespDTO> indexed = new LinkedHashMap<>();
        for (EntityRespDTO row : rows) {
            Long planId = personId(row, "plan_id");
            String department = text(row, "department_name");
            if (planId != null && !department.isEmpty()) {
                indexed.put(planId + "\n" + department, row);
            }
        }
        return indexed;
    }

    private List<EntityRespDTO> rowsOf(String registry, Long unitId) {
        List<EntityRespDTO> rows = new ArrayList<>();
        int pageNo = 1;
        long total = Long.MAX_VALUE;
        while ((long) (pageNo - 1) * PAGE_SIZE < total) {
            Map<String, Object> equals = new LinkedHashMap<>();
            equals.put("unit_registry", registry);
            equals.put("unit_id", String.valueOf(unitId));
            PageResult<EntityRespDTO> page = records.pageByFields(CATALOG, equals, pageNo, PAGE_SIZE);
            List<EntityRespDTO> list = page == null || page.getList() == null ? List.of() : page.getList();
            rows.addAll(list);
            total = page == null || page.getTotal() == null ? rows.size() : page.getTotal();
            if (list.size() < PAGE_SIZE) {
                break;
            }
            pageNo++;
        }
        return rows;
    }

    private static void requireUnit(String registry, Long unitId) {
        if (unitId == null || (!ORGANIZATION.equals(registry) && !FACILITY.equals(registry))) {
            throw new ServiceException(400, "请选择管理单元");
        }
    }

    private static String rowName(Long unitId, Long planId, String department) {
        String name = unitId + " " + planId + " " + department;
        return name.length() <= 200 ? name : name.substring(0, 200);
    }

    private static EmergencyCommandRosterUnitRespVO unit(String registry, Long id, String name, String kind) {
        EmergencyCommandRosterUnitRespVO row = new EmergencyCommandRosterUnitRespVO();
        row.setRegistry(registry);
        row.setId(id);
        row.setName(name);
        row.setKind(kind);
        return row;
    }

    private static Long personId(EntityRespDTO row, String code) {
        String raw = text(row, code);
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

    private static String nameOf(EntityRespDTO row) {
        Object name = row.getBaseFields() == null ? null : row.getBaseFields().get("name");
        return name == null ? "" : String.valueOf(name).trim();
    }

    private static String text(EntityRespDTO row, String code) {
        return text(field(row, code));
    }

    private static Object field(EntityRespDTO row, String code) {
        if (row == null) {
            return null;
        }
        Object value = row.getBaseFields() == null ? null : row.getBaseFields().get(code);
        if (value == null && row.getCustomFields() != null) {
            value = row.getCustomFields().get(code);
        }
        return value;
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }
}
