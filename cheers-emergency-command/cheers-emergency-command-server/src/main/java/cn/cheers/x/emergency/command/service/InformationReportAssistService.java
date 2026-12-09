package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.InformationReportDraftRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.InformationReportItemRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.InformationReportSubmissionRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.InformationReportSubmitReqVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.facility.FacilityOwningFieldCodes;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.cheers.x.emergency.command.service.RecordFields.field;

/**
 * 按预案上的信息上报安排打开表并代填已知内容。
 *
 * 管什么：列出这起事件所选预案的上报安排，打开这一行指定的表，提交后记在这起事件上。
 * 不管什么：不改预案，不完成某一步，不新建表单。
 * 禁止：按预案名称决定收件方或时限。有信息报送图时，初报和续报只勾图上已经选中的紧急通讯录，不用安排里的文字。这一行没有表单名称，或名称对不上已经建好的表时，不另选一张。
 */
@Service
public class InformationReportAssistService {

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String OP_SUBMIT_REPORT = "submit_report";

    @Resource
    private DynamicRecordGateway records;
    @Resource
    private EmergencyCommandRosterService roster;
    @Resource
    private EmergencyReportReminderService reportReminders;
    @Resource
    private JdbcTemplate jdbcTemplate;

    /** 这起事件所选预案上的信息上报。还没写时是空列表。 */
    public List<InformationReportItemRespVO> list(String eventId) {
        OpenReport open = open(eventId);
        List<InformationReportItemRespVO> items = new ArrayList<>();
        for (InformationReportPlan.Row row : open.rows()) {
            items.add(toItem(row, formId(row.formName()), open.event()));
        }
        return items;
    }

    /**
     * 打开这一行的表，并填上这起事件已经有的发生时间、接报说明和所属公司。
     * 收件方随这一行带回，不写进接收方填写的格子。
     */
    public InformationReportDraftRespVO draft(String eventId, String code, String recordId) {
        OpenReport open = open(eventId);
        InformationReportPlan.Row row = requireRow(open.rows(), code);
        Sheet sheet = requireSheet(row);
        InformationReportDraftRespVO draft = new InformationReportDraftRespVO();
        draft.setCode(row.code());
        draft.setSheet(row.sheet());
        draft.setSheetLabel(InformationReportPlan.sheetLabel(row.sheet()));
        draft.setWhenText(row.whenText());
        draft.setRecipients(row.recipients());
        draft.setFormName(row.formName());
        draft.setFormId(String.valueOf(sheet.id()));
        draft.setFormConf(sheet.conf());
        draft.setFormFields(sheet.fields());
        if (StringUtils.hasText(recordId)) {
            Map<String, Object> stored = InformationReportPlan.submittedValues(
                    field(open.event(), EmergencyCommandFields.EVENT_TIMELINE), row.code(), recordId);
            if (stored == null) {
                throw new ServiceException(400, "这一次续报没有找到");
            }
            draft.setValues(stored);
        } else {
            draft.setValues(InformationReportPlan.prefill(
                    row.sheet(),
                    LocalDateTime.now().format(CLOCK),
                    text(field(open.event(), EmergencyCommandFields.OCCURRED_AT)),
                    text(field(open.event(), EmergencyCommandFields.INTAKE_NOTE)),
                    companyName(open.event())));
        }
        return draft;
    }

    /**
     * 人核对后提交。记在这起事件的脉络上，用这一行的编号，不要求步骤上挂着表。
     * 写入走已有的「上报信息」。这一次勾选的发送对象写进脉络。
     * 成功后发出 emergency/{事件编号}/submit_report。只有预警或响应中可以提交。
     */
    public void submit(InformationReportSubmitReqVO req) {
        OpenReport open = open(req.getEventId());
        String status = text(field(open.event(), EmergencyCommandFields.EVENT_STATUS));
        if (!EmergencyCommandFields.STATUS_WARNING.equals(status)
                && !EmergencyCommandFields.STATUS_RESPONDING.equals(status)) {
            throw new ServiceException(400, "现在这个阶段不能提交信息上报");
        }
        InformationReportPlan.Row row = requireRow(open.rows(), req.getCode());
        List<String> picked = InformationReportPlan.chosen(row.recipients(), req.getRecipients());
        InformationReportPlan.Row sent = new InformationReportPlan.Row(
                row.code(), row.sheet(), row.whenText(), picked, row.formName());
        Sheet sheet = requireSheet(row);
        Map<String, Object> inputs = new LinkedHashMap<>();
        inputs.put("planId", text(field(open.event(), EmergencyCommandFields.PLAN_ID)));
        inputs.put("level", levelOf(open.event(), row.sheet(), status));
        inputs.put("nodeKey", row.code());
        inputs.put("reportFormId", String.valueOf(sheet.id()));
        inputs.put("description", InformationReportPlan.sentence(sent));
        inputs.put("recipients", picked);
        if (req.getFormData() != null && !req.getFormData().isEmpty()) {
            inputs.put("formData", req.getFormData());
        }
        records.runOperation(EmergencyCommandFields.EVENT_CATALOG, open.event().getId(), OP_SUBMIT_REPORT, inputs);
        reportReminders.sync(open.event().getId());
    }

    private OpenReport open(String eventId) {
        long id = parseId(eventId);
        EntityRespDTO event = records.get(id, EmergencyCommandFields.EVENT_CATALOG);
        if (event == null) {
            throw new ServiceException(400, "事件不存在");
        }
        String planId = text(field(event, EmergencyCommandFields.PLAN_ID));
        if (!StringUtils.hasText(planId)) {
            throw new ServiceException(400, "这起事件还没有选定预案");
        }
        EntityRespDTO plan = records.get(parseId(planId), EmergencyCommandFields.PLAN_CATALOG);
        if (plan == null) {
            throw new ServiceException(400, "预案不存在");
        }
        List<InformationReportPlan.Row> rows = InformationReportPlan.read(
                field(plan, InformationReportPlan.FIELD));
        Object flow = field(plan, EmergencyCommandFields.INFORMATION_REPORT_FLOW);
        if (InformationReportFlow.configured(flow)) {
            rows = recipientsFromFlow(rows, flow);
        }
        return new OpenReport(event, rows);
    }

    /** 初报、续报的可勾选对象改成图上选中的通讯录。预警通知仍用安排里的文字。 */
    private List<InformationReportPlan.Row> recipientsFromFlow(
            List<InformationReportPlan.Row> rows, Object flow) {
        List<InformationReportPlan.Row> next = new ArrayList<>();
        for (InformationReportPlan.Row row : rows) {
            if (!InformationReportPlan.SHEET_INITIAL.equals(row.sheet())
                    && !InformationReportPlan.SHEET_FOLLOWUP.equals(row.sheet())) {
                next.add(row);
                continue;
            }
            List<String> names = new ArrayList<>();
            for (Long contactId : InformationReportFlow.contactIds(flow, row.sheet())) {
                EntityRespDTO contact = records.get(contactId, EmergencyCommandFields.CONTACT_CATALOG);
                String name = contact == null ? "" : text(RecordFields.name(contact));
                if (!name.isEmpty() && !names.contains(name)) {
                    names.add(name);
                }
            }
            next.add(new InformationReportPlan.Row(
                    row.code(), row.sheet(), row.whenText(), List.copyOf(names), row.formName()));
        }
        return List.copyOf(next);
    }

    private InformationReportPlan.Row requireRow(List<InformationReportPlan.Row> rows, String code) {
        String wanted = text(code);
        for (InformationReportPlan.Row row : rows) {
            if (row.code().equals(wanted)) {
                return row;
            }
        }
        throw new ServiceException(400, "这份预案没有这一次上报");
    }

    /** 这一行写明的表。名称空着或库里没有这张表时拒绝。 */
    private Sheet requireSheet(InformationReportPlan.Row row) {
        Long id = formId(row.formName());
        if (id == null) {
            throw new ServiceException(400, row.formName().isEmpty() ? "这一次上报还没有指定表" : "这张表还没有建好");
        }
        List<Map<String, Object>> found = jdbcTemplate.queryForList(
                "SELECT conf, fields FROM bpm_form WHERE deleted = false AND id = ?", id);
        if (found.isEmpty() || found.get(0).get("conf") == null || found.get(0).get("fields") == null) {
            throw new ServiceException(400, "这张表还没有建好");
        }
        return new Sheet(id, String.valueOf(found.get(0).get("conf")),
                JSON.parseArray(String.valueOf(found.get(0).get("fields")), String.class));
    }

    private Long formId(String formName) {
        if (!StringUtils.hasText(formName)) {
            return null;
        }
        List<Long> ids = jdbcTemplate.query(
                "SELECT id FROM bpm_form WHERE deleted = false AND name = ? ORDER BY id DESC LIMIT 1",
                (rs, rowNum) -> rs.getLong("id"),
                formName.trim());
        return ids.isEmpty() ? null : ids.get(0);
    }

    private String levelOf(EntityRespDTO event, String sheet, String status) {
        if (InformationReportPlan.SHEET_WARNING.equals(sheet)) {
            return EmergencyCommandFields.LEVEL_WARNING;
        }
        String level = text(field(event, EmergencyCommandFields.RESPONSE_LEVEL));
        if (!level.isEmpty()) {
            return level;
        }
        if (EmergencyCommandFields.STATUS_WARNING.equals(status)) {
            return EmergencyCommandFields.LEVEL_WARNING;
        }
        throw new ServiceException(400, "这起事件还没有响应级别");
    }

    /** 这起事件已经定出的公司。定不出就空着，不另写一家。 */
    private String companyName(EntityRespDTO event) {
        Long facilityId = FacilityOwningFieldCodes.extractId(field(event, EmergencyCommandFields.FACILITY));
        Long segmentId = FacilityOwningFieldCodes.extractId(field(event, EmergencyCommandFields.PIPELINE_SEGMENT));
        Long orgId = roster.organizationAt(facilityId, segmentId, EmergencyOrgLevels.COMPANY);
        if (orgId == null) {
            return "";
        }
        EntityRespDTO org = records.get(orgId, EmergencyCommandRosterService.ORGANIZATION);
        String name = org == null ? "" : text(RecordFields.name(org));
        return name;
    }

    private InformationReportItemRespVO toItem(InformationReportPlan.Row row, Long formId, EntityRespDTO event) {
        InformationReportItemRespVO item = new InformationReportItemRespVO();
        item.setCode(row.code());
        item.setSheet(row.sheet());
        item.setSheetLabel(InformationReportPlan.sheetLabel(row.sheet()));
        item.setWhenText(row.whenText());
        item.setRecipients(row.recipients());
        Object timeline = field(event, EmergencyCommandFields.EVENT_TIMELINE);
        item.setSentRecipients(InformationReportPlan.sentNames(timeline, row.code()));
        item.setRepeatable(InformationReportPlan.SHEET_FOLLOWUP.equals(row.sheet()));
        List<InformationReportSubmissionRespVO> submissions = new ArrayList<>();
        if (Boolean.TRUE.equals(item.getRepeatable())) {
            for (InformationReportPlan.Submission submission : InformationReportPlan.submissions(timeline, row.code())) {
                InformationReportSubmissionRespVO one = new InformationReportSubmissionRespVO();
                one.setRecordId(submission.recordId());
                one.setAt(submission.at());
                one.setRecipients(submission.recipients());
                submissions.add(one);
            }
        }
        item.setSubmissions(submissions);
        item.setFormName(row.formName());
        item.setFormId(formId == null ? "" : String.valueOf(formId));
        return item;
    }

    private static long parseId(String raw) {
        try {
            long id = Long.parseLong(text(raw));
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // 下面统一拒绝。
        }
        throw new ServiceException(400, "编号不对");
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private record OpenReport(EntityRespDTO event, List<InformationReportPlan.Row> rows) {
    }

    private record Sheet(long id, String conf, List<String> fields) {
    }
}
