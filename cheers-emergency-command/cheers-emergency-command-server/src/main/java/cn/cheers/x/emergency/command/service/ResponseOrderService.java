package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.ResponseOrderDraftRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.ResponseOrderIssueReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.ResponseOrderOptionRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.ResponseOrderSignTicketReqVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.cheers.x.emergency.command.service.RecordFields.field;

/**
 * 下达启动指令和宣布解除的指令单。
 *
 * 管什么：打开时按这起事件的指挥机构填好能定的格子，受理单位和受令单位按已经定下的公司和所属单位填，并带上已经建好的表纸。人核对后发出，记在事件脉络上。
 * 不管什么：不改预案步骤，不替人完成这一步，不新建表单，不走表单管理的权限。
 * 禁止：这一步说明里没有下达启动指令或宣布解除时发指令单。签发人、发令人、受令人、填表和审核人不从指挥机构以外的人里挑。受理单位和受令单位不从组织架构以外的单位里挑。没有签署就发出。
 */
@Service
public class ResponseOrderService {

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String OP_ISSUE = "issue_response_order";
    private static final String FORM_NAME = "公司突发事件应急响应启动令";
    private static final String IMAGE_PREFIX = "data:image/png;base64,";

    @Resource
    private DynamicRecordGateway records;
    @Resource
    private EmergencyCommandOrgService commandOrg;
    @Resource
    private EmergencyCommandRosterService roster;
    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private ResponseOrderSignTicketService signTickets;

    /** 打开指令单时的已填内容。签发人没有组长就空着。公司和所属单位定不出时，受理单位和受令单位空着。 */
    public ResponseOrderDraftRespVO draft(String eventId, String level, String nodeKey) {
        OpenOrder open = openOrder(eventId, level, nodeKey);
        String now = LocalDateTime.now().format(CLOCK);
        List<ResponseOrderOptionRespVO> people = commandOrg.orderPeople(open.event(), open.level());
        UnitCatalog units = unitCatalog();
        ResponseOrderDraftRespVO draft = new ResponseOrderDraftRespVO();
        draft.setTitle(ResponseOrderTexts.title(open.kind()));
        draft.setPeople(people);
        draft.setGroups(commandOrg.orderGroups(open.event(), open.level()));
        draft.setUnits(units.roots());
        draft.setIssuer(leaderOption(people));
        draft.setIssuedAt(now);
        String commander = matchingPerson(people, currentCommander());
        draft.setTransmitter(commander);
        draft.setTransmittedAt(now);
        Long facilityId = FacilityOwningFieldCodes.extractId(field(open.event(), EmergencyCommandFields.FACILITY));
        Long segmentId = FacilityOwningFieldCodes.extractId(field(open.event(), EmergencyCommandFields.PIPELINE_SEGMENT));
        draft.setReceiveOrg(units.value(roster.organizationAt(facilityId, segmentId, EmergencyOrgLevels.COMPANY)));
        draft.setReceiveUnit(units.value(roster.organizationAt(facilityId, segmentId, EmergencyOrgLevels.UNIT)));
        draft.setFiller(commander);
        draft.setContent(ResponseOrderTexts.content(open.kind(), open.planName(), open.level()));
        fillSheet(draft);
        return draft;
    }

    /** 已经建好的指令单表纸。没有这张表时拒绝，不另画一套格子。 */
    private void fillSheet(ResponseOrderDraftRespVO draft) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT conf, fields FROM bpm_form WHERE deleted = false AND name = ? ORDER BY id DESC LIMIT 1",
                FORM_NAME);
        if (rows.isEmpty()) {
            throw new ServiceException(400, "指令单还没有建好");
        }
        Object conf = rows.get(0).get("conf");
        Object fields = rows.get(0).get("fields");
        if (conf == null || fields == null) {
            throw new ServiceException(400, "指令单还没有建好");
        }
        draft.setFormConf(String.valueOf(conf));
        draft.setFormFields(JSON.parseArray(String.valueOf(fields), String.class));
    }

    /**
     * 给这一位审核人出签署码。审核人必须是这起事件指挥机构里的人。码本身不记到事件上。
     */
    public String openSignTicket(ResponseOrderSignTicketReqVO req) {
        OpenOrder open = openOrder(req.getEventId(), req.getLevel(), req.getNodeKey());
        String reviewer = text(req.getReviewer());
        if (!containsOption(commandOrg.orderPeople(open.event(), open.level()), reviewer)) {
            throw new ServiceException(400, "请从指挥机构里选择审核人");
        }
        return signTickets.open(reviewer);
    }

    /**
     * 核对后发出。按人提交的内容记在这起事件的脉络上。
     * 发令人、签发人、受令人、填表和审核人必须是这起事件指挥机构里的项。
     * 受理单位和受令单位必须是组织架构树上的单位。空着的签发人、受理单位、受令单位和受令人可以不选。审核人必须签过。
     */
    public void issue(ResponseOrderIssueReqVO req) {
        OpenOrder open = openOrder(req.getEventId(), req.getLevel(), req.getNodeKey());
        List<ResponseOrderOptionRespVO> people = commandOrg.orderPeople(open.event(), open.level());
        List<ResponseOrderOptionRespVO> units = receiveUnits();
        String issuer = text(req.getIssuer());
        String transmitter = text(req.getTransmitter());
        String receiveOrg = text(req.getReceiveOrg());
        String receiveUnit = text(req.getReceiveUnit());
        String receiver = text(req.getReceiver());
        String filler = text(req.getFiller());
        String reviewer = text(req.getReviewer());
        if (!issuer.isEmpty() && !containsOption(people, issuer)) {
            throw new ServiceException(400, "签发人不在这起事件的指挥机构里");
        }
        if (!containsOption(people, transmitter)) {
            throw new ServiceException(400, "请从指挥机构里选择发令人");
        }
        if (!receiveOrg.isEmpty() && !containsOption(units, receiveOrg)) {
            throw new ServiceException(400, "受理单位不在组织架构里");
        }
        if (!receiveUnit.isEmpty() && !containsOption(units, receiveUnit)) {
            throw new ServiceException(400, "受令单位不在组织架构里");
        }
        if (!receiver.isEmpty() && !containsOption(people, receiver)) {
            throw new ServiceException(400, "受令人不在这起事件的指挥机构里");
        }
        if (!containsOption(people, filler)) {
            throw new ServiceException(400, "请从指挥机构里选择填表人");
        }
        if (!containsOption(people, reviewer)) {
            throw new ServiceException(400, "请从指挥机构里选择审核人");
        }
        String signature = text(req.getSignature());
        if (!signature.startsWith(IMAGE_PREFIX) || signature.length() > ResponseOrderSignTicketService.MAX_IMAGE_LENGTH) {
            throw new ServiceException(400, "请审核人扫码签署");
        }
        String issuedAt = clock(req.getIssuedAt(), "签发时间");
        String transmittedAt = clock(req.getTransmittedAt(), "传令时间");
        String receivedAt = text(req.getReceivedAt());
        if (!receivedAt.isEmpty()) {
            receivedAt = clock(receivedAt, "受令时间");
        }
        String reviewedAt = clock(req.getReviewedAt(), "审核时间");
        String content = text(req.getContent());
        if (content.isEmpty()) {
            throw new ServiceException(400, "请填写命令内容");
        }
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("planId", text(field(open.event(), EmergencyCommandFields.PLAN_ID)));
        inputs.put("level", open.level());
        inputs.put("nodeKey", open.nodeKey());
        inputs.put("issuer", issuer);
        inputs.put("issuedAt", issuedAt);
        inputs.put("transmitter", transmitter);
        inputs.put("transmittedAt", transmittedAt);
        inputs.put("receiveOrg", receiveOrg);
        inputs.put("orderContent", content);
        inputs.put("receiveUnit", receiveUnit);
        inputs.put("receiver", receiver);
        inputs.put("receivedAt", receivedAt);
        inputs.put("remark", text(req.getRemark()));
        inputs.put("filler", filler);
        inputs.put("reviewer", reviewer);
        inputs.put("reviewedAt", reviewedAt);
        inputs.put("signature", signature);
        records.runOperation(EmergencyCommandFields.EVENT_CATALOG, open.event().getId(), OP_ISSUE, inputs);
    }

    /**
     * 受理单位和受令单位的选项。按组织架构的上下级收成一棵树，不取指挥组。
     * 树上每一格只写单位自己的名字。同名单位记下的值带上上级，避免两支「永清作业区」分不清。
     * 上级不在这批单位里的，放在最上面一层。
     */
    private List<ResponseOrderOptionRespVO> receiveUnits() {
        return unitCatalog().roots();
    }

    /**
     * 组织架构树，以及每个单位在下拉里记下的值。
     * 打开时用这个值填受理单位和受令单位，发出时也用同一份值核对。
     */
    private UnitCatalog unitCatalog() {
        Map<Long, String> names = new LinkedHashMap<>();
        Map<Long, Long> parents = new LinkedHashMap<>();
        Map<String, Integer> nameCount = new HashMap<>();
        for (EntityRespDTO row : records.listAll("organization")) {
            if (row == null || row.getId() == null) {
                continue;
            }
            String name = text(RecordFields.name(row));
            if (name.isEmpty()) {
                continue;
            }
            names.put(row.getId(), name);
            Long parentId = RecordFields.parentId(row);
            if (parentId != null) {
                parents.put(row.getId(), parentId);
            }
            nameCount.merge(name, 1, Integer::sum);
        }
        Map<Long, ResponseOrderOptionRespVO> byId = new LinkedHashMap<>();
        for (Map.Entry<Long, String> entry : names.entrySet()) {
            String name = entry.getValue();
            String value = name;
            if (nameCount.getOrDefault(name, 0) > 1) {
                String parentName = names.get(parents.get(entry.getKey()));
                if (parentName != null && !parentName.isEmpty()) {
                    value = parentName + " · " + name;
                }
            }
            ResponseOrderOptionRespVO option = new ResponseOrderOptionRespVO();
            option.setLabel(name);
            option.setValue(value);
            option.setChildren(new ArrayList<>());
            byId.put(entry.getKey(), option);
        }
        List<ResponseOrderOptionRespVO> roots = new ArrayList<>();
        for (Map.Entry<Long, ResponseOrderOptionRespVO> entry : byId.entrySet()) {
            ResponseOrderOptionRespVO parent = byId.get(parents.get(entry.getKey()));
            if (parent == null || parent == entry.getValue()) {
                roots.add(entry.getValue());
            } else {
                parent.getChildren().add(entry.getValue());
            }
        }
        sortUnitTree(roots);
        Map<Long, String> values = new LinkedHashMap<>();
        for (Map.Entry<Long, ResponseOrderOptionRespVO> entry : byId.entrySet()) {
            values.put(entry.getKey(), entry.getValue().getValue());
        }
        return new UnitCatalog(roots, values);
    }

    /** 同一层按名称排。没有下级的格子不再带空列表。 */
    private static void sortUnitTree(List<ResponseOrderOptionRespVO> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        nodes.sort(Comparator.comparing(item -> item.getLabel() == null ? "" : item.getLabel()));
        for (ResponseOrderOptionRespVO node : nodes) {
            if (node.getChildren() == null || node.getChildren().isEmpty()) {
                node.setChildren(null);
                continue;
            }
            sortUnitTree(node.getChildren());
        }
    }

    /** 公司应急领导小组组长那一项。没有这项时返回空。 */
    private static String leaderOption(List<ResponseOrderOptionRespVO> people) {
        String prefix = "公司应急领导小组 · 组长 · ";
        for (ResponseOrderOptionRespVO option : people) {
            if (option.getValue() != null && option.getValue().startsWith(prefix)) {
                return option.getValue();
            }
        }
        return "";
    }

    /** 正在指挥的这个人已经在指挥机构里时，用那一项。不在里面就空着。 */
    private static String matchingPerson(List<ResponseOrderOptionRespVO> people, String name) {
        if (name.isEmpty()) {
            return "";
        }
        String suffix = " · " + name;
        for (ResponseOrderOptionRespVO option : people) {
            if (option.getValue() != null && option.getValue().endsWith(suffix)) {
                return option.getValue();
            }
        }
        return "";
    }

    private static boolean containsOption(List<ResponseOrderOptionRespVO> options, String value) {
        if (options == null) {
            return false;
        }
        for (ResponseOrderOptionRespVO option : options) {
            if (value.equals(option.getValue()) || containsOption(option.getChildren(), value)) {
                return true;
            }
        }
        return false;
    }

    private OpenOrder openOrder(String eventId, String levelRaw, String nodeKeyRaw) {
        long id = parseId(eventId);
        EntityRespDTO event = records.get(id, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            throw new ServiceException(400, "事件不存在");
        }
        String status = text(field(event, EmergencyCommandFields.EVENT_STATUS));
        // 响应中和后期处置都能发指令单。进入后期处置不取消这一步。
        if (!EmergencyCommandFields.STATUS_RESPONDING.equals(status)
                && !EmergencyCommandFields.STATUS_AFTERMATH.equals(status)) {
            throw new ServiceException(400, "事件还不是响应中");
        }
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        if (!StringUtils.hasText(planId)) {
            throw new ServiceException(400, "这起事件还没有选定预案");
        }
        EntityRespDTO plan = records.get(parseId(planId), EmergencyCommandFields.PLAN_CATALOG);
        if (plan == null) {
            throw new ServiceException(400, "预案不存在");
        }
        String level = text(levelRaw);
        String nodeKey = text(nodeKeyRaw);
        String description = EmergencyCommandSteps.stepDescription(
                field(plan, EmergencyCommandFields.STEP_TREE),
                field(plan, EmergencyCommandFields.WARNING_STEPS),
                field(plan, EmergencyCommandFields.AFTERMATH_STEPS),
                level,
                nodeKey);
        String kind = ResponseOrderTexts.kind(description);
        if (kind.isEmpty()) {
            throw new ServiceException(400, "这一步没有指令单");
        }
        return new OpenOrder(event, RecordFields.name(plan), level, nodeKey, kind);
    }

    private static String currentCommander() {
        String name = SecurityFrameworkUtils.getLoginUserNickname();
        return name == null ? "" : name.trim();
    }

    private static String clock(String raw, String label) {
        String text = text(raw);
        try {
            return LocalDateTime.parse(text, CLOCK).format(CLOCK);
        } catch (DateTimeParseException ex) {
            throw new ServiceException(400, label + "格式不对");
        }
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(text(raw));
        } catch (NumberFormatException ex) {
            throw new ServiceException(400, "事件不存在");
        }
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private record OpenOrder(EntityRespDTO event, String planName, String level, String nodeKey, String kind) {
    }

    /** 组织架构树，以及每个单位在下拉里记下的值。没有这家单位时返回空。 */
    private record UnitCatalog(List<ResponseOrderOptionRespVO> roots, Map<Long, String> values) {
        private String value(Long orgId) {
            if (orgId == null) {
                return "";
            }
            String value = values.get(orgId);
            return value == null ? "" : value;
        }
    }
}
