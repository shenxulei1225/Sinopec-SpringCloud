package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityCreateReqVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelFieldAssignmentDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelFieldAssignmentMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationCriterion;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationEffect;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StandardRulesTest {

    private CatalogRecordCounter counter;
    private ModelMapper modelMapper;
    private ModelFieldAssignmentMapper assignmentMapper;
    private EntityService entityService;
    private OperationRuleRegistry registry;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        counter = mock(CatalogRecordCounter.class);
        modelMapper = mock(ModelMapper.class);
        assignmentMapper = mock(ModelFieldAssignmentMapper.class);
        entityService = mock(EntityService.class);
        ObjectProvider<OperationCriterion> criteria = mock(ObjectProvider.class);
        when(criteria.iterator()).thenAnswer(i -> Stream.<OperationCriterion>of(
                new StandardCriteria.Required(), new StandardCriteria.Empty(), new StandardCriteria.ValueIn(),
                new StandardCriteria.InputMatchesField(), new StandardCriteria.Unique(counter),
                new StandardCriteria.ReferenceExists(counter), new StandardCriteria.RelatedRecordExists(counter),
                new StandardCriteria.DatetimeNotPassed())
                .iterator());
        ObjectProvider<OperationEffect> effects = mock(ObjectProvider.class);
        when(effects.iterator()).thenAnswer(i -> Stream.<OperationEffect>of(
                new StandardEffects.SetNow(), new StandardEffects.SetValue(), new StandardEffects.CopyInput(),
                new StandardEffects.ModelDefault(modelMapper, assignmentMapper),
                new StandardEffects.AppendFieldLine(),
                new LinkedRecordEffects.CreateLinkedRecord(entityService, modelMapper)).iterator());
        registry = new OperationRuleRegistry(criteria, effects);
        registry.afterSingletonsInstantiated();
    }

    @Test
    void when_onlyChecksMatchingRecords() {
        String rules = """
                [{"rule":"required","field":"internal_user_id","when":{"holder_kind":"内部人员"},"message":"内部人员只填写组织里的持证人"}]
                """;

        registry.checkAll(rules, create(Map.of("holder_kind", "外部施工人员")));
        ServiceException error = assertThrows(ServiceException.class,
                () -> registry.checkAll(rules, create(Map.of("holder_kind", "内部人员"))));
        assertEquals("内部人员只填写组织里的持证人", error.getMessage());
    }

    @Test
    void whenFilled_skipsUntilListedFieldsPresent() {
        String rules = """
                [{"rule":"required","field":"work_order_plan_end","whenFilled":["work_order_plan_start"],"message":"计划开始和计划结束要一起填"}]
                """;
        registry.checkAll(rules, create(Map.of()));
        ServiceException error = assertThrows(ServiceException.class, () -> registry.checkAll(rules, create(Map.of(
                "work_order_plan_start", "2026-01-01 00:00:00"))));
        assertEquals("计划开始和计划结束要一起填", error.getMessage());
    }

    @Test
    void emptyAndValueIn_rejectWrongValues() {
        assertThrows(ServiceException.class, () -> registry.checkAll(
                "[{\"rule\":\"empty\",\"field\":\"external_worker_id\"}]", create(Map.of("external_worker_id", 3))));
        assertThrows(ServiceException.class, () -> registry.checkAll(
                "[{\"rule\":\"value_in\",\"field\":\"holder_kind\",\"values\":[\"内部人员\"]}]", create(Map.of())));
    }

    @Test
    void valueIn_acceptsInputPrefix() {
        String rules = "[{\"rule\":\"value_in\",\"field\":\"$input:result\",\"values\":[\"误报\",\"重复\"]}]";
        registry.checkAll(rules, operation(Map.of("result", "误报"), Map.of()));
        assertThrows(ServiceException.class, () -> registry.checkAll(rules, operation(Map.of("result", "属实"), Map.of())));
    }

    @Test
    void appendFieldLine_appendsTimestampedLineWithPlaceholders() {
        OperationContext context = operation(Map.of("note", "现场确认", "result", "误报"),
                Map.of("alarm_handling_trace", "2026-01-01 10:00 产生。"));

        registry.applyAll("""
                [{"rule":"append_field_line","field":"alarm_handling_trace","line":"人工复核。结果{result}。{note}"}]
                """, context);

        String staged = String.valueOf(context.staged().get("alarm_handling_trace"));
        assertTrue(staged.startsWith("2026-01-01 10:00 产生。\n"));
        assertTrue(staged.contains("人工复核。结果误报。现场确认"));
    }

    @Test
    void datetimeNotPassed_rejectsPastValues() {
        String rules = "[{\"rule\":\"datetime_not_passed\",\"field\":\"permit_valid_until\",\"message\":\"许可已过期\"}]";
        registry.checkAll(rules, operation(Map.of(), Map.of("permit_valid_until", "2099-01-01 00:00:00")));
        ServiceException error = assertThrows(ServiceException.class, () -> registry.checkAll(rules,
                operation(Map.of(), Map.of("permit_valid_until", "2000-01-01 00:00:00"))));
        assertEquals("许可已过期", error.getMessage());
    }

    @Test
    void inputMatchesField_comparesInputWithStoredLink() {
        String rules = "[{\"rule\":\"input_matches_field\",\"input\":\"workOrderId\",\"field\":\"work_order_id\"}]";
        Map<String, Object> stored = Map.of("work_order_id", Map.of("id", 7L, "name", "WO-7"));

        registry.checkAll(rules, operation(Map.of("workOrderId", "7"), stored));
        assertThrows(ServiceException.class, () -> registry.checkAll(rules, operation(Map.of("workOrderId", 8), stored)));
    }

    @Test
    void unique_countsOtherRecordsWithSameValues() {
        when(counter.count(eq("external_worker"), eq(Map.of("id_document_no", "3501")), eq(9L), any()))
                .thenReturn(1);
        OperationContext context = new OperationContext("external_worker", "update", 9L, 1L, false,
                new HashMap<>(Map.of("id_document_no", "3501")), Map.of());

        assertThrows(ServiceException.class, () -> registry.checkAll(
                "[{\"rule\":\"unique\",\"fields\":[\"id_document_no\"]}]", context));
    }

    @Test
    void setNowAndCopyInput_stageFields() {
        OperationContext context = operation(Map.of("remark", " 资料不全 "), Map.of());

        registry.applyAll("""
                [{"rule":"set_now","field":"handle_time"},{"rule":"copy_input","input":"remark","field":"handle_remark"}]
                """, context);

        assertNotNull(context.staged().get("handle_time"));
        assertEquals("资料不全", context.staged().get("handle_remark"));
    }

    @Test
    void setValue_stagesLiteral() {
        OperationContext context = operation(Map.of(), Map.of());
        registry.applyAll("[{\"rule\":\"set_value\",\"field\":\"work_order_status\",\"value\":\"DISPATCHED\"}]", context);
        assertEquals("DISPATCHED", context.staged().get("work_order_status"));
    }

    @Test
    void createLinkedRecord_createsWithCarryAndFromInputs() {
        ModelDO model = new ModelDO();
        model.setId(88L);
        model.setCode("work_order_repair");
        model.setDeleted(false);
        when(modelMapper.selectByCode("work_order_repair")).thenReturn(model);
        when(entityService.create(any())).thenReturn(501L);

        OperationContext context = new OperationContext("maintanance", "dispatch", 12L, 1L, false,
                new HashMap<>(Map.of(
                        "workContent", "换密封",
                        "teamId", 3,
                        "handlingTime", "2026-01-02 10:00:00",
                        "title", "泵房漏水")),
                Map.of("facility_id", 9L, "equipment_id", 44L));

        registry.applyAll("""
                [{"rule":"create_linked_record","catalog":"work_order","modelCode":"work_order_repair",
                  "carry":{"facility_id":"facility_id","work_order_equipment":"equipment_id","work_order_repair_request":"$entityId"},
                  "fromInputs":{"work_order_content":"workContent","work_order_team":"teamId","work_order_handle_time":"handlingTime"},
                  "set":{"work_order_status":"DISPATCHED"},"backReference":"work_order_id","nameFrom":"title"}]
                """, context);

        assertEquals(501L, context.staged().get("work_order_id"));
        ArgumentCaptor<EntityCreateReqVO> captor = ArgumentCaptor.forClass(EntityCreateReqVO.class);
        verify(entityService).create(captor.capture());
        EntityCreateReqVO req = captor.getValue();
        assertEquals("work_order", req.getRegistryCode());
        assertEquals(88L, req.getBaseFields().get("modelId"));
        assertEquals("泵房漏水", req.getBaseFields().get("name"));
        Object repairRef = req.getCustomFields().get("work_order_repair_request");
        assertTrue(repairRef instanceof Map<?, ?>);
        assertEquals(12L, ((Map<?, ?>) repairRef).get("id"));
        assertEquals("maintanance", ((Map<?, ?>) repairRef).get("entityTypeCode"));
        assertEquals("DISPATCHED", req.getCustomFields().get("work_order_status"));
        assertEquals("换密封", req.getCustomFields().get("work_order_content"));
    }

    @Test
    void modelDefault_writesDefaultAndRejectsMissingOrOutOfRange() {
        ModelDO model = new ModelDO();
        model.setCode("cert-welder");
        model.setDeleted(false);
        when(modelMapper.selectById(5L)).thenReturn(model);
        String rules = """
                [{"rule":"model_default","field":"certificate_work_range","required":true,"values":["焊接","动火"]}]
                """;

        when(assignmentMapper.selectByModelCodeAndFieldCode("cert-welder", "certificate_work_range"))
                .thenReturn(assignment("焊接"));
        OperationContext context = createWithModel(5L, Map.of("certificate_work_range", "随便填"));
        registry.applyAll(rules, context);
        assertEquals("焊接", context.staged().get("certificate_work_range"));

        when(assignmentMapper.selectByModelCodeAndFieldCode("cert-welder", "certificate_work_range"))
                .thenReturn(assignment("潜水"));
        assertThrows(ServiceException.class, () -> registry.applyAll(rules, createWithModel(5L, Map.of())));

        when(assignmentMapper.selectByModelCodeAndFieldCode("cert-welder", "certificate_work_range"))
                .thenReturn(null);
        assertThrows(ServiceException.class, () -> registry.applyAll(rules, createWithModel(5L, Map.of())));
    }

    @Test
    void modelDefault_onlyWhenModelChanged_skipsPlainUpdate() {
        OperationContext context = new OperationContext("action", "update", 9L, 5L, false, new HashMap<>(), Map.of());

        registry.applyAll("[{\"rule\":\"model_default\",\"field\":\"action_domain\",\"onlyWhenModelChanged\":true}]",
                context);

        assertTrue(context.staged().isEmpty());
    }

    @Test
    void unknownRuleOrMissingParam_failsLoudly() {
        assertThrows(ServiceException.class, () -> registry.checkAll("[{\"rule\":\"no_such_rule\"}]", create(Map.of())));
        assertThrows(ServiceException.class, () -> registry.applyAll("[{\"rule\":\"set_now\"}]", create(Map.of())));
    }

    @Test
    void nonDefaultFieldValue_prefersStagedThenSubmitted() {
        OperationContext context = new OperationContext("work_order", "assign", 3L, 1L, false,
                new HashMap<>(Map.of("work_order_assignee", 8L)),
                Map.of("work_order_assignee", 2L, "work_order_team", 5L));
        assertEquals("8", OperationContext.textOf(context.fieldValue("work_order_assignee")));
        context.stage("work_order_assignee", 9L);
        assertEquals("9", OperationContext.textOf(context.fieldValue("work_order_assignee")));
    }

    private static OperationContext create(Map<String, Object> submitted) {
        return createWithModel(1L, submitted);
    }

    private static OperationContext createWithModel(Long modelId, Map<String, Object> submitted) {
        return new OperationContext("cert", "create", null, modelId, false, new HashMap<>(submitted), Map.of());
    }

    private static OperationContext operation(Map<String, Object> inputs, Map<String, Object> stored) {
        return new OperationContext("maintanance", "close", 3L, 1L, false, new HashMap<>(inputs), stored);
    }

    private static ModelFieldAssignmentDO assignment(String value) {
        ModelFieldAssignmentDO assignment = new ModelFieldAssignmentDO();
        assignment.setDefaultValue(value);
        return assignment;
    }
}
