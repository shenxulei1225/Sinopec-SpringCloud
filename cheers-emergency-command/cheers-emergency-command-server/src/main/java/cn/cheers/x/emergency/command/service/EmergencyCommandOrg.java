package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgFormationRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgGroupRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgLinkRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgPersonRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandOrgSeatRespVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 预案上的指挥班子，以及启动时抄到事件上的那一份名单。
 *
 * 管什么：
 * - 预案上按等级存指挥图。每个框是一个指挥小组或部门：
 *   { id, name, secondName, parentId, attach, line, supportTo, duties, formation, seats }。
 *   formation 只在不是常设机构时有。standing 为 false。mark 写在框上，activate、leader 写在详情。
 *   后期按 standing 和 activate 判断这次响应要不要成立这一组。常设机构不写 formation。
 *   attach 为 down 表示下级，为 right 表示右侧挂靠。
 *   row-left、row-right 表示和父框同一行，分别在左侧、右侧。
 *   没有 parentId 的是这一级的顶层。框的挂靠只决定摆在哪。
 *   连线只认 links。每条写起点、终点和种类。kind 为 lead 是管理流程，为 support 是支持流程。
 *   箭头从起点指向终点。没有连线就是没有连线。启动时这些连线随框一起抄到事件上。
 *   席位只写席位名和需要的职务说明。预案不写人，不写电话和邮箱。
 * - 启动时把预案上的框抄到事件上。人只按这座场站往上对上的那一级、这一份预案的人员配置抄。这一级没选人就空着。
 * - 指挥页的框只显示小组或部门名。悬浮名单的职务来自预案。
 *   写主要负责人或负责人的格子，这个部门 A 岗和 B 岗都有任职人时，悬浮名单显示这两个岗，可以换成另一岗。
 *   只有一岗有人时，只显示这一岗的任职人，不给切换。写分管领导的格子不从人员配置取人。
 *   写成具体职务的格子，列出这个职务上已经任命的人，不给 A、B 岗。没有人时只显示职务。
 * 不管什么：不在这里规定每个企业一个职务只能有几个人。生病、调拨时的代理不写成又一位在任者。
 * 禁止：本级没选职务时用其他单位的人；具体职务的格子改去读 A/B；打开图时把人写回事件；把 B 岗的姓名并进 A 岗同一串。
 */
public final class EmergencyCommandOrg {

    static final String MISSING_PERSON = "人员不存在";

    private EmergencyCommandOrg() {
    }

    /**
     * 席位。departmentName 是这个职务所属的部门。
     * dutyCode 为 manager 时，人是该部门 A 岗职务的任职人。deputy 是 B 岗。supervising 不从人员配置取人。
     * dutyCode 为 named 时，postName 是公司里已经建好的职务名称，例如党委书记、办公室经理。
     * 这种格子的人从该公司这个职务的任职读取，有几位列几位，不经过 A/B。
     */
    public static final String NAMED_DUTY = "named";
    public record Seat(String role, String postName, String dutyCode, String departmentName) {
        public Seat(String role, String postName) {
            this(role, postName, "", "");
        }

        public Seat(String role, String postName, String dutyCode) {
            this(role, postName, dutyCode, "");
        }
    }

    /**
     * 不是常设机构时才有。
     * mark 写在架构图这个框上。activate、leader 写在详情。
     * 有这一份时 standing 就是 false。常设机构不建这一份。
     */
    public record Formation(String mark, String activate, String leader) {
    }

    /**
     * 图上的一个框。parentId 为空是顶层。
     * attach 只在有父框时有意义：down 下级，right 右侧挂靠，row-left / row-right 和父框同一行。
     * line、supportTo 只留在旧数据上。画线不读这两项，只读 links。
     * formation 只在不是常设机构时有。后期按它判断这次响应要不要成立这一组。
     * orgTier 是这一框用哪一级的人：集团、公司、所属单位。空着就沿父框。不从名称里猜。
     * 预案上原来写的省公司按公司读，原来写的所属公司按所属单位读。
     */
    public record Group(String id, String name, String secondName, String parentId, String attach,
                        String duties, List<String> levels, List<Seat> seats,
                        String line, List<String> supportTo, Formation formation, String orgTier) {
    }

    /** 一条已经定好方向的连线。kind 为 lead 或 support。 */
    public record Link(String id, String sourceId, String targetId, String kind) {
    }

    /** 打开指挥图时查到的一个人。姓名空着表示用户目录里没有这个编号。 */
    public record Contact(String name, String mobile, String email) {
    }

    /** 指挥页要显示的组和一句话原因。能显示时原因为空。还没抄到事件上时 groups 为空。 */
    public record Shown(List<EmergencyCommandOrgGroupRespVO> groups, String gap,
                        List<EmergencyCommandOrgLinkRespVO> links) {
    }

    /** 现场工作组只在 I 级和 II 级出现。其它等级用同一套指挥图，不带这一组。 */
    public static boolean showsFieldGroup(String level) {
        String current = text(level);
        return "I".equals(current) || "II".equals(current);
    }

    /**
     * 预案上的常设指挥机构。不等响应启动。
     * 各响应等级用同一套。只取预案里写的第一套，不按等级再换一套。
     * I 级和 II 级带上现场工作组。其它等级不带这一组。
     * 这里不带人。调用方再按人员配置填上已经选的人，不写回事件。没选人就空着。
     */
    public static Shown standing(Object template, String level) {
        List<Group> groups = parseTemplate(template);
        if (groups.isEmpty()) {
            return new Shown(List.of(), "这份预案还没有指挥机构", List.of());
        }
        String source = groups.get(0).levels().isEmpty() ? "" : groups.get(0).levels().get(0);
        List<Group> one = new ArrayList<>();
        for (Group group : groups) {
            if (!group.levels().contains(source)) {
                continue;
            }
            if ("现场工作组".equals(group.name()) && !showsFieldGroup(level)) {
                continue;
            }
            one.add(group);
        }
        if (one.isEmpty()) {
            return new Shown(List.of(), "这份预案还没有指挥机构", List.of());
        }
        Shown shown = show(snapshot(one, parseLinks(template)), source, Map.<Long, String>of());
        return new Shown(shown.groups(), shown.groups().isEmpty() ? shown.gap() : "", shown.links());
    }

    /** 这一格是公司里的具体职务，不是人员配置的 A、B 岗。正式任命了几位就列几位，不做成可切换的岗。 */
    public static boolean isNamedDuty(String dutyCode) {
        return NAMED_DUTY.equals(text(dutyCode));
    }

    /** 写主要负责人或负责人的格子。这两格才显示 A、B 岗。分管领导和具体职务不是。 */
    public static boolean usesRosterPosts(String dutyCode) {
        String duty = text(dutyCode);
        return "manager".equals(duty) || "deputy".equals(duty);
    }

    /**
     * 这个职务上已经任命的人，姓名都写在这一行。正式任命了几位就列几位。
     * 不做成可切换的角。生病、调拨时的代理不是又一位在任者，这里不补。
     * 没人时不填姓名。不用人员配置里的三列顶上。
     */
    public static void showNamed(
            EmergencyCommandOrgSeatRespVO seat, List<Long> holders, Map<Long, String> names) {
        if (seat == null || holders == null || holders.isEmpty()) {
            return;
        }
        Map<Long, String> safeNames = names == null ? Map.of() : names;
        List<EmergencyCommandOrgPersonRespVO> people = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        for (Long holder : holders) {
            if (holder != null && seen.add(holder)) {
                people.add(personOf(holder, "", safeNames));
            }
        }
        if (!people.isEmpty()) {
            seat.setPersons(people);
            seat.setStandIns(List.of());
        }
    }

    /**
     * 写主要负责人或负责人的格子。A 岗、B 岗都有任职人时，两个岗都放进可切换名单。
     * 主要负责人这一格默认停在 A 岗，负责人这一格默认停在 B 岗。事件上已经换成另一岗时，停在那一岗。
     * 同一岗有几位正式任命，姓名用顿号接在这一岗上，不拆成两个可切换的岗。
     * 只有一岗有人时不给切换，只列出这一岗的人。两岗都没人时不填姓名。
     * 不用事件上另存的编号冒充还没选的岗。具体职务和分管领导不走这里。
     */
    public static void showRosterCorners(
            EmergencyCommandOrgSeatRespVO seat,
            String groupId,
            List<Long> primary,
            List<Long> backup,
            Map<String, Long> chosen,
            Map<Long, String> names) {
        if (seat == null) {
            return;
        }
        List<Long> primaryHolders = distinctIds(primary);
        List<Long> backupHolders = distinctIds(backup);
        Map<Long, String> safeNames = names == null ? Map.of() : names;
        if (primaryHolders.isEmpty() || backupHolders.isEmpty()) {
            List<Long> only = primaryHolders.isEmpty() ? backupHolders : primaryHolders;
            if (!only.isEmpty()) {
                seat.setPersons(peopleOf(only, "", safeNames));
            }
            seat.setStandIns(List.of());
            return;
        }
        Long picked = chosen == null
                ? null
                : chosen.get(holderKey(groupId, text(seat.getDepartmentName()), text(seat.getDutyCode())));
        boolean backupActive = backupHolders.contains(picked)
                || (picked == null && "deputy".equals(text(seat.getDutyCode())));
        if (picked != null && primaryHolders.contains(picked)) {
            backupActive = false;
        }
        seat.setPersons(peopleOf(backupActive ? backupHolders : primaryHolders, "", safeNames));
        seat.setStandIns(List.of(
                corner(primaryHolders, "A", safeNames),
                corner(backupHolders, "B", safeNames)));
    }

    /**
     * 只列出这一列已经选中的任职人。不给 A、B 切换。
     * 没选人时不显示姓名。不用事件上另存的编号顶上。
     */
    public static void showConfigured(
            EmergencyCommandOrgSeatRespVO seat,
            String groupId,
            List<Long> column,
            Map<String, Long> chosenBySeat,
            Map<Long, String> names) {
        if (seat == null) {
            return;
        }
        List<Long> holders = column == null ? List.of() : column;
        Map<Long, String> safeNames = names == null ? Map.of() : names;
        if (holders.isEmpty()) {
            return;
        }
        if (seat.getPersons() != null && !seat.getPersons().isEmpty()) {
            seat.setStandIns(List.of());
            return;
        }
        List<EmergencyCommandOrgPersonRespVO> people = new ArrayList<>();
        for (Long holder : holders) {
            if (holder != null) {
                people.add(personOf(holder, "", safeNames));
            }
        }
        seat.setPersons(people);
        seat.setStandIns(List.of());
    }

    /**
     * 现场工作组这一格显示公司已经指派的人。没有指派时不显示姓名，也不给 A/B。
     */
    public static void showAssignee(EmergencyCommandOrgSeatRespVO seat, Long personId, Map<Long, String> names) {
        if (seat == null || personId == null) {
            return;
        }
        seat.setPersons(List.of(personOf(personId, "", names == null ? Map.of() : names)));
        seat.setStandIns(List.of());
    }

    /**
     * 指挥图上的现场工作组用这一起事件已经写下的职务和人。
     * 加过或删过的条数以事件上的为准。事件上还没有这一组时，沿用预案上的职务。
     */
    public static void showFieldGroup(
            EmergencyCommandOrgGroupRespVO group, Object snapshot, String level, Map<Long, String> names) {
        if (group == null) {
            return;
        }
        JSONArray seats = fieldSeatArray(snapshot, level);
        if (seats == null) {
            return;
        }
        List<EmergencyCommandOrgSeatRespVO> rows = new ArrayList<>();
        for (int index = 0; index < seats.size(); index++) {
            JSONObject seat = seats.getJSONObject(index);
            if (seat == null) {
                continue;
            }
            EmergencyCommandOrgSeatRespVO row = new EmergencyCommandOrgSeatRespVO();
            row.setIndex(index);
            row.setRole(text(seat.get("role")));
            row.setPostName(text(seat.get("postName")));
            row.setDepartmentName(text(seat.get("departmentName")));
            row.setDutyCode(text(seat.get("dutyCode")));
            List<Long> ids = ids(seat.get("personIds"));
            showAssignee(row, ids.isEmpty() ? null : ids.get(0), names);
            rows.add(row);
        }
        group.setSeats(rows);
    }

    /**
     * 把这一起事件的现场工作组写成提交的这些职务。
     * 已有位置保留部门和职务说明，只换人。新加的一条只有组内职务和人。
     * 每一份现场工作组都写成同一份，I 级和 II 级看到的人相同。不改预案。
     *
     * @return 新名单
     * @throws ServiceException 事件上还没有名单，或没有现场工作组，或位置对不上
     */
    public static JSONObject writeFieldGroup(Object snapshot, List<FieldMember> members) {
        JSONObject source = asObject(snapshot);
        if (source == null || source.getJSONArray("groups") == null) {
            throw new ServiceException(400, "启动响应后才能指派现场工作组");
        }
        JSONObject copy = JSON.parseObject(source.toJSONString());
        JSONArray groups = copy.getJSONArray("groups");
        boolean found = false;
        List<FieldMember> safe = members == null ? List.of() : members;
        for (int index = 0; index < groups.size(); index++) {
            JSONObject group = groups.getJSONObject(index);
            if (group == null || !"现场工作组".equals(text(group.get("name")))) {
                continue;
            }
            found = true;
            JSONArray oldSeats = group.getJSONArray("seats");
            JSONArray next = new JSONArray();
            for (FieldMember member : safe) {
                JSONObject seat = copiedSeat(oldSeats, member);
                if (member.personId() == null) {
                    seat.put("personIds", new JSONArray());
                } else {
                    seat.put("personIds", new JSONArray(List.of(member.personId())));
                }
                // 换人后，职务说明改成这个人自己的职务。不留预案上原来的职务。
                if (member.postName() != null) {
                    seat.put("postName", member.postName().trim());
                }
                seat.put("role", member.role());
                next.add(seat);
            }
            group.put("seats", next);
        }
        if (!found) {
            throw new ServiceException(400, "这份预案这一级没有现场工作组");
        }
        return copy;
    }

    /** 已有席位沿用部门和职务说明。新加的一条只有组内职务。 */
    private static JSONObject copiedSeat(JSONArray oldSeats, FieldMember member) {
        Integer seatIndex = member.seatIndex();
        if (seatIndex != null && oldSeats != null && seatIndex >= 0 && seatIndex < oldSeats.size()) {
            JSONObject stored = oldSeats.getJSONObject(seatIndex);
            if (stored != null) {
                return JSON.parseObject(stored.toJSONString());
            }
        }
        if (seatIndex != null) {
            throw new ServiceException(400, "这个席位已经不在这起事件的指挥机构里");
        }
        JSONObject seat = new JSONObject();
        seat.put("role", member.role());
        seat.put("postName", member.role());
        seat.put("departmentName", "");
        seat.put("dutyCode", "");
        return seat;
    }

    /**
     * 现场工作组的一条：已有位置、组内职务、这一起事件上的人。人可以空着。
     * postName 是这个人自己的职务。null 表示这次不改职务说明。
     */
    public record FieldMember(Integer seatIndex, String role, Long personId, String postName) {
        public FieldMember(Integer seatIndex, String role, Long personId) {
            this(seatIndex, role, personId, null);
        }
    }

    /**
     * 这一级现场工作组各席位上已经写下的人，按席位顺序。还没指派的一位是空。
     * 只读这一起事件上公司指派的人，不读人员配置。
     */
    public static List<Long> fieldAssignees(Object snapshot, String level) {
        List<Long> people = new ArrayList<>();
        JSONArray seats = fieldSeatArray(snapshot, level);
        if (seats == null) {
            return people;
        }
        for (int seatIndex = 0; seatIndex < seats.size(); seatIndex++) {
            JSONObject seat = seats.getJSONObject(seatIndex);
            List<Long> ids = seat == null ? List.of() : ids(seat.get("personIds"));
            people.add(ids.isEmpty() ? null : ids.get(0));
        }
        return people;
    }

    /**
     * 这次新写上现场工作组的组织架构人员。
     * 已经在这一组里的人不再列入。担任专家的编号是专家库编号，不列入。
     */
    public static List<FieldMember> newlyAssignedUsers(Object snapshot, String level, List<FieldMember> members) {
        Set<Long> already = userAssigneeIds(snapshot, level);
        List<FieldMember> fresh = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        if (members == null) {
            return fresh;
        }
        for (FieldMember member : members) {
            if (member == null || member.personId() == null || "专家".equals(member.role())) {
                continue;
            }
            if (already.contains(member.personId()) || !seen.add(member.personId())) {
                continue;
            }
            fresh.add(member);
        }
        return fresh;
    }

    /** 这一级现场工作组里，从组织架构选上的人。专家席位不在这里。 */
    public static Set<Long> userAssigneeIds(Object snapshot, String level) {
        Set<Long> ids = new LinkedHashSet<>();
        JSONArray seats = fieldSeatArray(snapshot, level);
        if (seats == null) {
            return ids;
        }
        for (int index = 0; index < seats.size(); index++) {
            JSONObject seat = seats.getJSONObject(index);
            if (seat == null || "专家".equals(text(seat.get("role")))) {
                continue;
            }
            ids.addAll(ids(seat.get("personIds")));
        }
        return ids;
    }

    /** 这一级现场工作组里，担任专家的人。编号是专家库的编号，不是用户目录。 */
    public static Set<Long> expertAssigneeIds(Object snapshot, String level) {
        Set<Long> ids = new LinkedHashSet<>();
        JSONArray seats = fieldSeatArray(snapshot, level);
        if (seats == null) {
            return ids;
        }
        for (int index = 0; index < seats.size(); index++) {
            JSONObject seat = seats.getJSONObject(index);
            if (seat == null || !"专家".equals(text(seat.get("role")))) {
                continue;
            }
            ids.addAll(ids(seat.get("personIds")));
        }
        return ids;
    }

    /** 这一级现场工作组的席位。事件上没有这一组时返回 null。 */
    private static JSONArray fieldSeatArray(Object snapshot, String level) {
        JSONArray groups = groupsOf(snapshot);
        if (groups == null) {
            return null;
        }
        String current = text(level);
        for (int index = 0; index < groups.size(); index++) {
            JSONObject group = groups.getJSONObject(index);
            if (group == null || !"现场工作组".equals(text(group.get("name")))) {
                continue;
            }
            if (!current.isEmpty() && !texts(group.get("levels")).contains(current)) {
                continue;
            }
            return group.getJSONArray("seats");
        }
        return null;
    }

    /**
     * 部门和职务编号是同一格。人已经按机构层级里的集团、公司、所属单位分好。
     * 组名和职务名称不参与找人。
     */
    public static String rosterKey(String department, String duty) {
        return text(department) + "\n" + text(duty);
    }

    /**
     * 启动时把 A 岗、B 岗当时的任职人记下来。具体职务另见带职务名单的重载。
     * 现场工作组不抄人员配置，人由公司在这一起事件里指派。
     */
    public static void copyRoster(JSONObject structure, Map<String, List<Long>> pairsByDepartment) {
        copyRoster(structure, pairsByDepartment, Map.of());
    }

    /**
     * 启动时把这一格当时的人记下来。
     * 写主要负责人的格子记下 A 岗职务当时的任职人。写负责人的记下 B 岗。具体职务把已经任命的人全部记下。
     * 现场工作组不抄，人由公司在这一起事件里指派。
     */
    public static void copyRoster(
            JSONObject structure,
            Map<String, List<Long>> pairsByDepartment,
            Map<String, List<Long>> namedByPost) {
        JSONArray groups = structure == null ? null : structure.getJSONArray("groups");
        if (groups == null) {
            return;
        }
        Map<String, List<Long>> pairs = pairsByDepartment == null ? Map.of() : pairsByDepartment;
        Map<String, List<Long>> named = namedByPost == null ? Map.of() : namedByPost;
        for (int index = 0; index < groups.size(); index++) {
            JSONObject group = groups.getJSONObject(index);
            if (group == null) {
                continue;
            }
            JSONArray seats = group.getJSONArray("seats");
            if (seats == null) {
                continue;
            }
            if ("现场工作组".equals(text(group.get("name")))) {
                continue;
            }
            for (int seatIndex = 0; seatIndex < seats.size(); seatIndex++) {
                JSONObject seat = seats.getJSONObject(seatIndex);
                if (seat == null) {
                    continue;
                }
                seat.remove("rosterPersonIds");
                if (isNamedDuty(text(seat.get("dutyCode")))) {
                    List<Long> holders = named.getOrDefault(text(seat.get("postName")), List.of());
                    if (!holders.isEmpty()) {
                        seat.put("personIds", new JSONArray(holders));
                    }
                    continue;
                }
                List<Long> pair = pairs.getOrDefault(rosterKey(
                        text(seat.get("departmentName")), text(seat.get("dutyCode"))), List.of());
                if (!pair.isEmpty()) {
                    seat.put("personIds", new JSONArray(pair));
                }
            }
        }
    }

    /** 事件名单上，每个部门和职务已经写下的当值人。还没写时没有这一项。 */
    public static Map<String, Long> chosenStandIns(Object snapshot) {
        JSONArray groups = groupsOf(snapshot);
        Map<String, Long> chosen = new LinkedHashMap<>();
        if (groups == null) {
            return chosen;
        }
        for (int index = 0; index < groups.size(); index++) {
            JSONObject group = groups.getJSONObject(index);
            if (group == null) {
                continue;
            }
            JSONArray seats = group.getJSONArray("seats");
            if (seats == null) {
                continue;
            }
            for (int seatIndex = 0; seatIndex < seats.size(); seatIndex++) {
                JSONObject seat = seats.getJSONObject(seatIndex);
                if (seat == null) {
                    continue;
                }
                List<Long> ids = ids(seat.get("personIds"));
                if (ids.isEmpty()) {
                    continue;
                }
                String department = text(seat.get("departmentName"));
                String duty = text(seat.get("dutyCode"));
                if (department.isEmpty() || duty.isEmpty()) {
                    continue;
                }
                chosen.put(holderKey(text(group.get("id")), department, duty), ids.get(0));
            }
        }
        return chosen;
    }

    /**
     * 把这一格的当值人改成指定的人，得到一份新名单。原名单不改。
     * 这一格只认组和部门、职务编号。不看职务名称，也不另加一格。
     *
     * @throws ServiceException 事件上还没有这个组，或这一格没有部门和职务
     */
    public static JSONObject standIn(
            Object snapshot, String groupId, String department, String dutyCode, Long personId) {
        if (personId == null) {
            throw new ServiceException(400, "没有指定要调整的职务");
        }
        return standIn(snapshot, groupId, department, dutyCode, List.of(personId));
    }

    /**
     * 把这一格的当值人改成这一岗上的全部任职人。原名单不改。
     * 同一岗有几位正式任命就写几位。不另加一格。
     *
     * @throws ServiceException 事件上还没有这个组，或这一格没有部门和职务，或没有要写入的人
     */
    public static JSONObject standIn(
            Object snapshot, String groupId, String department, String dutyCode, List<Long> personIds) {
        JSONObject source = asObject(snapshot);
        if (source == null || source.getJSONArray("groups") == null) {
            throw new ServiceException(400, "这起事件还没有指挥机构");
        }
        String wantedGroup = text(groupId);
        String wantedDepartment = text(department);
        String wantedDuty = text(dutyCode);
        List<Long> holders = distinctIds(personIds);
        if (wantedGroup.isEmpty() || wantedDepartment.isEmpty() || wantedDuty.isEmpty() || holders.isEmpty()) {
            throw new ServiceException(400, "没有指定要调整的职务");
        }
        JSONObject copy = JSON.parseObject(source.toJSONString());
        JSONArray groups = copy.getJSONArray("groups");
        JSONObject group = null;
        for (int index = 0; index < groups.size(); index++) {
            JSONObject row = groups.getJSONObject(index);
            if (row != null && wantedGroup.equals(text(row.get("id")))) {
                group = row;
                break;
            }
        }
        if (group == null) {
            throw new ServiceException(400, "这个部门已经不在这起事件的指挥机构里");
        }
        JSONArray seats = group.getJSONArray("seats");
        JSONObject seat = null;
        if (seats != null) {
            for (int index = 0; index < seats.size(); index++) {
                JSONObject row = seats.getJSONObject(index);
                if (row != null
                        && wantedDepartment.equals(text(row.get("departmentName")))
                        && wantedDuty.equals(text(row.get("dutyCode")))) {
                    seat = row;
                    break;
                }
            }
        }
        if (seat == null) {
            throw new ServiceException(400, "这一格没有抄下部门和职务");
        }
        seat.put("personIds", new JSONArray(holders));
        return copy;
    }

    /**
     * 同一框、同一部门、同一职务编号是这一格。
     * 别的响应等级里同名部门不覆盖这一格已经换成的人。
     */
    private static String holderKey(String groupId, String department, String dutyCode) {
        return text(groupId) + "\n" + text(department) + "\n" + text(dutyCode);
    }

    private static List<Long> distinctIds(List<Long> ids) {
        List<Long> holders = new ArrayList<>();
        if (ids == null) {
            return holders;
        }
        Set<Long> seen = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id != null && seen.add(id)) {
                holders.add(id);
            }
        }
        return holders;
    }

    private static List<EmergencyCommandOrgPersonRespVO> peopleOf(
            List<Long> ids, String mark, Map<Long, String> names) {
        List<EmergencyCommandOrgPersonRespVO> people = new ArrayList<>();
        for (Long id : ids) {
            people.add(personOf(id, mark, names));
        }
        return people;
    }

    /** 悬浮名单上的一个岗。编号用这一岗第一位任职人，姓名把这一岗的人用顿号接上。 */
    private static EmergencyCommandOrgPersonRespVO corner(List<Long> ids, String mark, Map<Long, String> names) {
        EmergencyCommandOrgPersonRespVO person = personOf(ids.get(0), mark, names);
        List<String> holderNames = new ArrayList<>();
        for (Long id : ids) {
            String name = names.get(id);
            holderNames.add(name == null || name.isBlank() ? MISSING_PERSON : name);
        }
        person.setName(String.join("、", holderNames));
        return person;
    }

    private static EmergencyCommandOrgPersonRespVO personOf(Long personId, String mark, Map<Long, String> names) {
        EmergencyCommandOrgPersonRespVO person = new EmergencyCommandOrgPersonRespVO();
        person.setId(String.valueOf(personId));
        String name = names.get(personId);
        person.setName(name == null || name.isBlank() ? MISSING_PERSON : name);
        person.setMobile("");
        person.setEmail("");
        person.setMark(mark);
        return person;
    }

    /** 只认写明不是常设、三句都在的成立说明。缺一句就当没有，不在框上留半句。 */
    private static Formation formationOf(JSONObject group) {
        return formationFrom(group == null ? null : group.getJSONObject("formation"));
    }

    private static Formation formationFrom(JSONObject row) {
        if (row == null || !row.containsKey("standing") || row.getBooleanValue("standing")) {
            return null;
        }
        String mark = text(row.get("mark"));
        String activate = text(row.get("activate"));
        String leader = text(row.get("leader"));
        if (mark.isEmpty() || activate.isEmpty() || leader.isEmpty()) {
            return null;
        }
        return new Formation(mark, activate, leader);
    }

    private static EmergencyCommandOrgFormationRespVO formationView(JSONObject row) {
        Formation formation = formationFrom(row);
        if (formation == null) {
            return null;
        }
        EmergencyCommandOrgFormationRespVO view = new EmergencyCommandOrgFormationRespVO();
        view.setStanding(false);
        view.setMark(formation.mark());
        view.setActivate(formation.activate());
        view.setLeader(formation.leader());
        return view;
    }

    /** 预案上各等级的指挥组，按等级先后排开。写错或空着就得到空列表，不补一组。 */
    public static List<Group> parseTemplate(Object raw) {
        JSONObject object = asObject(raw);
        JSONArray levels = object == null ? null : object.getJSONArray("levels");
        if (levels == null || levels.isEmpty()) {
            return List.of();
        }
        List<Group> parsed = new ArrayList<>();
        for (int i = 0; i < levels.size(); i++) {
            JSONObject levelRow = levels.getJSONObject(i);
            String level = levelRow == null ? "" : text(levelRow.get("level"));
            JSONArray groups = levelRow == null ? null : levelRow.getJSONArray("groups");
            if (level.isEmpty() || groups == null) {
                continue;
            }
            for (int j = 0; j < groups.size(); j++) {
                JSONObject group = groups.getJSONObject(j);
                String name = group == null ? "" : text(group.get("name"));
                if (name.isEmpty()) {
                    continue;
                }
                String parentId = text(group.get("parentId"));
                parsed.add(new Group(
                        text(group.get("id")),
                        name,
                        text(group.get("secondName")),
                        parentId,
                        attachOf(parentId, text(group.get("attach"))),
                        text(group.get("duties")),
                        List.of(level),
                        seats(group.getJSONArray("seats")),
                        lineOf(text(group.get("line"))),
                        stringList(group.getJSONArray("supportTo")),
                        formationOf(group),
                        text(group.get("orgTier"))));
            }
        }
        return parsed;
    }

    /** 预案上单独写下的连线。没有这一列时得到空列表，不按上下级再编一条。 */
    public static List<Link> parseLinks(Object raw) {
        JSONObject object = asObject(raw);
        JSONArray levels = object == null ? null : object.getJSONArray("levels");
        if (levels == null || levels.isEmpty()) {
            return List.of();
        }
        List<Link> links = new ArrayList<>();
        for (int i = 0; i < levels.size(); i++) {
            JSONObject levelRow = levels.getJSONObject(i);
            JSONArray rows = levelRow == null ? null : levelRow.getJSONArray("links");
            if (rows == null) {
                continue;
            }
            for (int j = 0; j < rows.size(); j++) {
                JSONObject link = rows.getJSONObject(j);
                if (link == null) {
                    continue;
                }
                String sourceId = text(link.get("sourceId"));
                String targetId = text(link.get("targetId"));
                if (sourceId.isEmpty() || targetId.isEmpty() || sourceId.equals(targetId)) {
                    continue;
                }
                String kind = "support".equals(text(link.get("kind"))) ? "support" : "lead";
                String id = text(link.get("id"));
                links.add(new Link(id.isEmpty() ? "l" + links.size() : id, sourceId, targetId, kind));
            }
        }
        return links;
    }

    /** 启动时写到事件上的名单。各级的组和席位都抄下，席位的人都空着。 */
    public static JSONObject snapshot(List<Group> groups) {
        return snapshot(groups, List.of());
    }

    /** 启动时写到事件上的名单，连同已经定好方向的连线。 */
    public static JSONObject snapshot(List<Group> groups, List<Link> links) {
        JSONArray rows = new JSONArray();
        for (Group group : groups) {
            JSONObject row = new JSONObject();
            row.put("id", group.id().isEmpty() ? "g" + rows.size() : group.id());
            row.put("name", group.name());
            row.put("secondName", group.secondName());
            row.put("duties", group.duties());
            if (!group.parentId().isEmpty()) {
                row.put("parentId", group.parentId());
                row.put("attach", attachOf(group.parentId(), group.attach()));
            }
            if (!group.line().isEmpty()) {
                row.put("line", group.line());
            }
            if (!group.supportTo().isEmpty()) {
                row.put("supportTo", new JSONArray(group.supportTo()));
            }
            if (group.formation() != null) {
                JSONObject formation = new JSONObject();
                formation.put("standing", false);
                formation.put("mark", group.formation().mark());
                formation.put("activate", group.formation().activate());
                formation.put("leader", group.formation().leader());
                row.put("formation", formation);
            }
            if (!text(group.orgTier()).isEmpty()) {
                row.put("orgTier", text(group.orgTier()));
            }
            row.put("levels", new JSONArray(group.levels()));
            JSONArray seats = new JSONArray();
            for (Seat seat : group.seats()) {
                JSONObject item = new JSONObject();
                item.put("role", seat.role());
                item.put("postName", seat.postName());
                if (!text(seat.dutyCode()).isEmpty()) {
                    item.put("dutyCode", text(seat.dutyCode()));
                }
                if (!text(seat.departmentName()).isEmpty()) {
                    item.put("departmentName", text(seat.departmentName()));
                }
                item.put("personIds", new JSONArray());
                seats.add(item);
            }
            row.put("seats", seats);
            rows.add(row);
        }
        JSONObject snapshot = new JSONObject();
        snapshot.put("groups", rows);
        JSONArray linkRows = new JSONArray();
        if (links != null) {
            for (Link link : links) {
                JSONObject item = new JSONObject();
                item.put("id", link.id());
                item.put("sourceId", link.sourceId());
                item.put("targetId", link.targetId());
                item.put("kind", link.kind());
                linkRows.add(item);
            }
        }
        snapshot.put("links", linkRows);
        return snapshot;
    }

    /**
     * 这一级要显示的组在名单里的位置。
     * 名单仍按抄下时的等级分开。现场工作组只在 I 级和 II 级出现。
     *
     * @return 位置列表；事件上还没有名单时返回 null
     */
    public static List<Integer> visibleGroupIndexes(Object snapshot, String level) {
        JSONArray groups = groupsOf(snapshot);
        if (groups == null) {
            return null;
        }
        String current = text(level);
        List<Integer> visible = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            JSONObject group = groups.getJSONObject(i);
            if (group == null || !texts(group.get("levels")).contains(current)) {
                continue;
            }
            if ("现场工作组".equals(text(group.get("name"))) && !showsFieldGroup(current)) {
                continue;
            }
            visible.add(i);
        }
        return visible;
    }

    /**
     * 这一级里公司应急领导小组的组长。只认组名和席位名都对上、并且已经写在这起事件名单上的人。
     * 没有这一组、没有组长席位、或席位上还没有人时返回空。不从别的组挑人。
     */
    public static Long companyLeadershipLeaderId(Object snapshot, String level) {
        JSONArray groups = groupsOf(snapshot);
        List<Integer> visible = visibleGroupIndexes(snapshot, level);
        if (groups == null || visible == null) {
            return null;
        }
        for (Integer index : visible) {
            JSONObject group = groups.getJSONObject(index);
            if (group == null || !"公司应急领导小组".equals(text(group.get("name")))) {
                continue;
            }
            JSONArray seats = group.getJSONArray("seats");
            if (seats == null) {
                continue;
            }
            for (int seatIndex = 0; seatIndex < seats.size(); seatIndex++) {
                JSONObject seat = seats.getJSONObject(seatIndex);
                if (seat == null || !"组长".equals(text(seat.get("role")))) {
                    continue;
                }
                List<Long> people = ids(seat.get("personIds"));
                return people.isEmpty() ? null : people.get(0);
            }
        }
        return null;
    }

    /** 这一级指挥机构里的组名。指令单的受理单位只从这里选。 */
    public static List<String> orderGroupNames(Object snapshot, String level) {
        List<String> names = new ArrayList<>();
        for (JSONObject group : visibleGroups(snapshot, level)) {
            String name = text(group.get("name"));
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        return names;
    }

    /**
     * 这一级席位上已经写下的人。指令单的签发人、发令人只从这里选。
     * 席位上没有人时不出现。不从别的名单补人。
     */
    public static List<OrderSeat> orderSeats(Object snapshot, String level) {
        List<OrderSeat> seats = new ArrayList<>();
        for (JSONObject group : visibleGroups(snapshot, level)) {
            JSONArray rows = group.getJSONArray("seats");
            if (rows == null) {
                continue;
            }
            String groupName = text(group.get("name"));
            for (int seatIndex = 0; seatIndex < rows.size(); seatIndex++) {
                JSONObject seat = rows.getJSONObject(seatIndex);
                if (seat == null) {
                    continue;
                }
                List<Long> people = ids(seat.get("personIds"));
                if (people.isEmpty()) {
                    continue;
                }
                seats.add(new OrderSeat(groupName, text(seat.get("role")), people.get(0)));
            }
        }
        return seats;
    }

    /** 指令单选项里的一个席位。人必须已经写在这起事件上。 */
    public record OrderSeat(String groupName, String role, Long personId) {
    }

    private static List<JSONObject> visibleGroups(Object snapshot, String level) {
        List<JSONObject> rows = new ArrayList<>();
        JSONArray groups = groupsOf(snapshot);
        List<Integer> visible = visibleGroupIndexes(snapshot, level);
        if (groups == null || visible == null) {
            return rows;
        }
        for (Integer index : visible) {
            JSONObject group = groups.getJSONObject(index);
            if (group != null) {
                rows.add(group);
            }
        }
        return rows;
    }

    /** 当前等级的席位上已经选定的人员编号，用来一次查出姓名。 */
    public static Set<Long> personIds(Object snapshot, String level) {
        Set<Long> ids = new LinkedHashSet<>();
        JSONArray groups = groupsOf(snapshot);
        List<Integer> visible = visibleGroupIndexes(snapshot, level);
        if (groups == null || visible == null) {
            return ids;
        }
        for (Integer index : visible) {
            JSONObject group = groups.getJSONObject(index);
            Long head = longId(group.get("headPersonId"));
            if (head != null) {
                ids.add(head);
            }
            JSONArray seats = group.getJSONArray("seats");
            for (int s = 0; seats != null && s < seats.size(); s++) {
                JSONObject seat = seats.getJSONObject(s);
                if (seat != null) {
                    ids.addAll(ids(seat.get("personIds")));
                }
            }
        }
        return ids;
    }

    /**
     * 只读事件上的名单。事件上还没有名单、预案没写班子、或这一级没有要成立的组，用一句话说明。
     *
     * @param names 人员编号到姓名。查不到的编号显示「人员不存在」
     */
    public static Shown show(Object snapshot, String level, Map<Long, String> names) {
        Map<Long, Contact> contacts = new LinkedHashMap<>();
        if (names != null) {
            names.forEach((id, name) -> contacts.put(id, new Contact(name == null ? "" : name, "", "")));
        }
        return show(snapshot, level, contacts, true);
    }

    /** 与 {@link #show(Object, String, Map)} 相同，电话和邮箱一起带上。 */
    public static Shown show(Object snapshot, String level, Map<Long, Contact> contacts, boolean withContact) {
        Map<Long, Contact> safe = contacts == null ? Map.of() : contacts;
        JSONArray all = groupsOf(snapshot);
        List<Integer> visible = visibleGroupIndexes(snapshot, level);
        if (all == null || visible == null) {
            return new Shown(List.of(), "这起事件还没有抄下指挥机构", List.of());
        }
        List<EmergencyCommandOrgGroupRespVO> groups = new ArrayList<>();
        for (Integer index : visible) {
            groups.add(toGroup(all.getJSONObject(index), index, safe));
        }
        if (!groups.isEmpty()) {
            return new Shown(groups, "", linksFor(asObject(snapshot), groups));
        }
        String gap = !all.isEmpty() ? "这一级没有指挥组" : "这份预案还没有指挥机构";
        return new Shown(List.of(), gap, List.of());
    }

    /**
     * 换掉一个席位的人，得到一份新名单。原名单不改。
     *
     * @return 新名单
     * @throws ServiceException 事件上还没有名单，或这个位置上没有这个组、这个席位
     */
    public static JSONObject assign(Object snapshot, int groupIndex, int seatIndex, List<Long> personIds) {
        JSONObject source = asObject(snapshot);
        if (source == null || source.getJSONArray("groups") == null) {
            throw new ServiceException(400, "启动响应后才能选指挥组人员");
        }
        JSONObject copy = JSON.parseObject(source.toJSONString());
        JSONArray groups = copy.getJSONArray("groups");
        JSONObject group = groupIndex >= 0 && groupIndex < groups.size() ? groups.getJSONObject(groupIndex) : null;
        JSONArray seats = group == null ? null : group.getJSONArray("seats");
        JSONObject seat = seats != null && seatIndex >= 0 && seatIndex < seats.size() ? seats.getJSONObject(seatIndex) : null;
        if (seat == null) {
            throw new ServiceException(400, "这个席位已经不在这起事件的指挥机构里");
        }
        seat.put("personIds", new JSONArray(new ArrayList<>(new LinkedHashSet<>(personIds))));
        return copy;
    }

    /** 名单里这个位置的组名和席位名，记脉络用。位置不对时为空。 */
    public static String[] seatLabel(Object snapshot, int groupIndex, int seatIndex) {
        JSONArray groups = groupsOf(snapshot);
        JSONObject group = groups != null && groupIndex >= 0 && groupIndex < groups.size()
                ? groups.getJSONObject(groupIndex) : null;
        JSONArray seats = group == null ? null : group.getJSONArray("seats");
        JSONObject seat = seats != null && seatIndex >= 0 && seatIndex < seats.size() ? seats.getJSONObject(seatIndex) : null;
        if (seat == null) {
            return new String[]{"", ""};
        }
        return new String[]{text(group.get("name")), text(seat.get("role"))};
    }

    /**
     * 换掉一个部门的负责人。personId 为空就是清空这一格。原名单不改。
     *
     * @throws ServiceException 事件上还没有名单，或这个位置上没有这个部门
     */
    public static JSONObject assignHead(Object snapshot, int groupIndex, Long personId) {
        JSONObject source = asObject(snapshot);
        if (source == null || source.getJSONArray("groups") == null) {
            throw new ServiceException(400, "启动响应后才能调整部门负责人");
        }
        JSONObject copy = JSON.parseObject(source.toJSONString());
        JSONArray groups = copy.getJSONArray("groups");
        JSONObject group = groupIndex >= 0 && groupIndex < groups.size() ? groups.getJSONObject(groupIndex) : null;
        if (group == null) {
            throw new ServiceException(400, "这个部门已经不在这起事件的指挥机构里");
        }
        if (personId == null) {
            group.remove("headPersonId");
        } else {
            group.put("headPersonId", personId);
        }
        return copy;
    }

    private static EmergencyCommandOrgGroupRespVO toGroup(JSONObject group, int index, Map<Long, Contact> contacts) {
        EmergencyCommandOrgGroupRespVO row = new EmergencyCommandOrgGroupRespVO();
        row.setIndex(index);
        row.setId(text(group.get("id")));
        row.setName(text(group.get("name")));
        row.setSecondName(text(group.get("secondName")));
        row.setParentId(text(group.get("parentId")));
        row.setAttach(text(group.get("attach")));
        row.setLine(text(group.get("line")));
        row.setSupportTo(stringList(group.getJSONArray("supportTo")));
        row.setDuties(text(group.get("duties")));
        row.setOrgTier(text(group.get("orgTier")));
        row.setFormation(formationView(group.getJSONObject("formation")));
        Long head = longId(group.get("headPersonId"));
        if (head != null) {
            row.setHead(toPerson(head, contacts));
        }
        List<EmergencyCommandOrgSeatRespVO> seats = new ArrayList<>();
        JSONArray seatRows = group.getJSONArray("seats");
        for (int s = 0; seatRows != null && s < seatRows.size(); s++) {
            JSONObject seat = seatRows.getJSONObject(s);
            if (seat == null) {
                continue;
            }
            EmergencyCommandOrgSeatRespVO item = new EmergencyCommandOrgSeatRespVO();
            item.setIndex(s);
            item.setRole(text(seat.get("role")));
            item.setPostName(text(seat.get("postName")));
            item.setDutyCode(text(seat.get("dutyCode")));
            item.setDepartmentName(text(seat.get("departmentName")));
            List<EmergencyCommandOrgPersonRespVO> persons = new ArrayList<>();
            for (Long id : ids(seat.get("personIds"))) {
                persons.add(toPerson(id, contacts));
            }
            item.setPersons(persons);
            seats.add(item);
        }
        row.setSeats(seats);
        return row;
    }

    private static EmergencyCommandOrgPersonRespVO toPerson(Long id, Map<Long, Contact> contacts) {
        Contact contact = contacts.get(id);
        EmergencyCommandOrgPersonRespVO person = new EmergencyCommandOrgPersonRespVO();
        person.setId(String.valueOf(id));
        person.setName(contact == null || contact.name().isBlank() ? MISSING_PERSON : contact.name());
        person.setMobile(contact == null ? "" : contact.mobile());
        person.setEmail(contact == null ? "" : contact.email());
        return person;
    }

    private static Long longId(Object raw) {
        if (raw instanceof Number number) {
            return number.longValue();
        }
        String value = text(raw);
        if (value.isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static List<Seat> seats(JSONArray raw) {
        List<Seat> seats = new ArrayList<>();
        for (int i = 0; raw != null && i < raw.size(); i++) {
            JSONObject seat = raw.getJSONObject(i);
            if (seat == null) {
                continue;
            }
            String role = text(seat.get("role"));
            String postName = text(seat.get("postName"));
            if (role.isEmpty() || postName.isEmpty()) {
                continue;
            }
            seats.add(new Seat(role, postName, text(seat.get("dutyCode")), text(seat.get("departmentName"))));
        }
        return seats;
    }

    /**
     * 只返回已经写下、并且两端都在当前等级里的连线。
     * 没有这一列时得到空列表，不按上下级再编一条。
     */
    private static List<EmergencyCommandOrgLinkRespVO> linksFor(
            JSONObject snapshot, List<EmergencyCommandOrgGroupRespVO> groups) {
        if (snapshot == null || !snapshot.containsKey("links")) {
            return List.of();
        }
        Set<String> ids = new LinkedHashSet<>();
        for (EmergencyCommandOrgGroupRespVO group : groups) {
            if (group.getId() != null && !group.getId().isEmpty()) {
                ids.add(group.getId());
            }
        }
        JSONArray rows = snapshot.getJSONArray("links");
        List<EmergencyCommandOrgLinkRespVO> links = new ArrayList<>();
        if (rows == null) {
            return links;
        }
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (row == null) {
                continue;
            }
            String sourceId = text(row.get("sourceId"));
            String targetId = text(row.get("targetId"));
            if (!ids.contains(sourceId) || !ids.contains(targetId)) {
                continue;
            }
            EmergencyCommandOrgLinkRespVO link = new EmergencyCommandOrgLinkRespVO();
            link.setId(text(row.get("id")));
            link.setSourceId(sourceId);
            link.setTargetId(targetId);
            link.setKind("support".equals(text(row.get("kind"))) ? "support" : "lead");
            links.add(link);
        }
        return links;
    }

    private static JSONArray groupsOf(Object snapshot) {
        JSONObject object = asObject(snapshot);
        if (object == null) {
            return null;
        }
        JSONArray groups = object.getJSONArray("groups");
        return groups == null ? new JSONArray() : groups;
    }

    private static List<Long> ids(Object raw) {
        List<Long> values = new ArrayList<>();
        for (String text : texts(raw)) {
            try {
                values.add(Long.valueOf(text));
            } catch (NumberFormatException ignored) {
                // 名单只存人员编号。不是编号的值不当成人。
            }
        }
        return values;
    }

    private static List<String> texts(Object raw) {
        List<String> values = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                String value = text(item);
                if (!value.isEmpty()) {
                    values.add(value);
                }
            }
        }
        return values;
    }

    private static JSONObject asObject(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof JSONObject object) {
            return object;
        }
        if (raw instanceof Map<?, ?> map) {
            return new JSONObject(map);
        }
        if (raw instanceof String text) {
            String trimmed = text.trim();
            if (trimmed.isEmpty()) {
                return null;
            }
            return JSON.parseObject(trimmed);
        }
        return JSON.parseObject(JSON.toJSONString(raw));
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    /** 有父框时保留右侧挂靠和同一行左右。其余写成下级。顶层没有挂法。 */
    private static String attachOf(String parentId, String raw) {
        if (parentId.isEmpty()) {
            return "";
        }
        return switch (raw) {
            case "right", "row-left", "row-right" -> raw;
            default -> "down";
        };
    }

    /** 只认实线管理流程和虚线支持流程。别的写法不当成虚线。 */
    private static String lineOf(String raw) {
        return "support".equals(raw) || "lead".equals(raw) ? raw : "";
    }

    private static List<String> stringList(JSONArray raw) {
        if (raw == null) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            String value = text(raw.get(i));
            if (!value.isEmpty()) {
                values.add(value);
            }
        }
        return values;
    }
}
