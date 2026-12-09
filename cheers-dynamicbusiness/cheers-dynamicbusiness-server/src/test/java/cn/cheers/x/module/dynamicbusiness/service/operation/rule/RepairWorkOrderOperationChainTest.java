package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityCreateReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityUpdateReqVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.service.category.CategoryUserRelationService;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationDefinition;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationLogWriter;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationQueryService;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationService;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationAccess;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationCriterion;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationEffect;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleRegistry;
import cn.cheers.x.module.dynamicbusiness.service.tenantcapability.CatalogBusinessEnablementGate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 报修受理→派工、工单领走→开工→完工的业务操作链。
 *
 * <p>管什么：用 V314/V316 同口径的操作定义，驱动 BusinessOperationService.executeInternal，
 * 证明条件与效果按顺序生效，并把工单编号回写到报修。</p>
 * <p>不管什么：页面权限、HTTP、真实库表。</p>
 * <p>禁止：ensure 补目录；跳过规则注册表直接改状态。</p>
 */
class RepairWorkOrderOperationChainTest {

    private static final long LOGIN_USER = 100L;
    private static final long TEAM_ID = 3L;
    private static final long REPAIR_ID = 12L;
    private static final long WORK_ORDER_MODEL_ID = 88L;

    private BusinessOperationQueryService queryService;
    private EntityService entityService;
    private BusinessOperationLogWriter logWriter;
    private CatalogBusinessEnablementGate catalogGate;
    private CategoryUserRelationService categoryUserRelationService;
    private ModelMapper modelMapper;
    private BusinessOperationService service;

    private final Map<Long, EntityRespVO> repairStore = new HashMap<>();
    private final Map<Long, EntityRespVO> workOrderStore = new HashMap<>();
    private final AtomicLong nextWorkOrderId = new AtomicLong(500L);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        queryService = mock(BusinessOperationQueryService.class);
        entityService = mock(EntityService.class);
        logWriter = mock(BusinessOperationLogWriter.class);
        catalogGate = mock(CatalogBusinessEnablementGate.class);
        categoryUserRelationService = mock(CategoryUserRelationService.class);
        modelMapper = mock(ModelMapper.class);
        OperationAccess operationAccess = mock(OperationAccess.class);

        ObjectProvider<OperationCriterion> criteria = mock(ObjectProvider.class);
        when(criteria.iterator()).thenAnswer(i -> Stream.<OperationCriterion>of(
                new StandardCriteria.Required(),
                new StandardCriteria.Empty(),
                new StandardCriteria.ValueIn(),
                new StandardCriteria.InputMatchesField(),
                new StandardCriteria.UserInTeam(categoryUserRelationService),
                new StandardCriteria.FieldIsCurrentUser())
                .iterator());
        ObjectProvider<OperationEffect> effects = mock(ObjectProvider.class);
        when(effects.iterator()).thenAnswer(i -> Stream.<OperationEffect>of(
                new StandardEffects.SetNow(),
                new StandardEffects.SetValue(),
                new StandardEffects.SetCurrentUser(),
                new StandardEffects.CopyInput(),
                new LinkedRecordEffects.CreateLinkedRecord(entityService, modelMapper))
                .iterator());
        OperationRuleRegistry registry = new OperationRuleRegistry(criteria, effects);
        registry.afterSingletonsInstantiated();

        service = new BusinessOperationService();
        ReflectionTestUtils.setField(service, "queryService", queryService);
        ReflectionTestUtils.setField(service, "ruleRegistry", registry);
        ReflectionTestUtils.setField(service, "logWriter", logWriter);
        ReflectionTestUtils.setField(service, "entityService", entityService);
        ReflectionTestUtils.setField(service, "operationAccess", operationAccess);
        ReflectionTestUtils.setField(service, "catalogBusinessEnablementGate", catalogGate);

        when(queryService.find("maintanance", "accept")).thenReturn(Optional.of(acceptDef()));
        when(queryService.find("maintanance", "dispatch")).thenReturn(Optional.of(dispatchDef()));
        when(queryService.find("work_order", "claim")).thenReturn(Optional.of(claimDef()));
        when(queryService.find("work_order", "start")).thenReturn(Optional.of(startDef()));
        when(queryService.find("work_order", "complete")).thenReturn(Optional.of(completeDef()));

        when(categoryUserRelationService.listUserIds(TEAM_ID)).thenReturn(List.of(LOGIN_USER));

        ModelDO repairModel = new ModelDO();
        repairModel.setId(WORK_ORDER_MODEL_ID);
        repairModel.setCode("work_order_repair");
        repairModel.setDeleted(false);
        when(modelMapper.selectByCode("work_order_repair")).thenReturn(repairModel);

        EntityRespVO repair = entity(REPAIR_ID, "maintanance", Map.of(
                "entityTypeCode", "maintanance",
                "modelId", 1L,
                "name", "泵房漏水",
                "handle_status", "submitted",
                "facility_id", 9L,
                "equipment_id", 44L,
                "phenomenon", "渗水"));
        repairStore.put(REPAIR_ID, repair);

        when(entityService.get(anyLong(), eq("maintanance"))).thenAnswer(inv ->
                copy(repairStore.get(inv.getArgument(0, Long.class))));
        when(entityService.get(anyLong(), eq("work_order"))).thenAnswer(inv ->
                copy(workOrderStore.get(inv.getArgument(0, Long.class))));

        doAnswer(inv -> {
            EntityUpdateReqVO req = inv.getArgument(0);
            String type = String.valueOf(req.getBaseFields().get("entityTypeCode"));
            EntityRespVO stored = "work_order".equals(type)
                    ? workOrderStore.get(req.getId())
                    : repairStore.get(req.getId());
            stored.setBaseFields(new HashMap<>(req.getBaseFields()));
            stored.setCustomFields(new HashMap<>(
                    req.getCustomFields() == null ? Map.of() : req.getCustomFields()));
            return null;
        }).when(entityService).updateByOperation(any());

        when(entityService.create(any())).thenAnswer(inv -> {
            EntityCreateReqVO req = inv.getArgument(0);
            long id = nextWorkOrderId.incrementAndGet();
            EntityRespVO created = entity(id, "work_order", new HashMap<>());
            created.getBaseFields().putAll(req.getBaseFields());
            created.setCustomFields(new HashMap<>(
                    req.getCustomFields() == null ? Map.of() : req.getCustomFields()));
            workOrderStore.put(id, created);
            return id;
        });
    }

    @Test
    void acceptDispatchClaimStartComplete_composeInOrder() {
        try (MockedStatic<SecurityFrameworkUtils> security = mockStatic(SecurityFrameworkUtils.class)) {
            security.when(SecurityFrameworkUtils::getLoginUserId).thenReturn(LOGIN_USER);
            security.when(SecurityFrameworkUtils::getLoginUserNickname).thenReturn("张三");

            service.executeInternal("maintanance", REPAIR_ID, "accept", Map.of());
            assertEquals("accepted", field(repairStore.get(REPAIR_ID), "handle_status"));
            assertNotNull(field(repairStore.get(REPAIR_ID), "handle_time"));

            service.executeInternal("maintanance", REPAIR_ID, "dispatch", Map.of(
                    "workContent", "换密封",
                    "teamId", TEAM_ID,
                    "handlingTime", "2026-01-02 10:00:00",
                    "title", "泵房漏水",
                    "handlerName", "张三"));
            assertEquals("dispatched", field(repairStore.get(REPAIR_ID), "handle_status"));
            Object workOrderIdRaw = field(repairStore.get(REPAIR_ID), "work_order_id");
            assertNotNull(workOrderIdRaw);
            long workOrderId = Long.parseLong(String.valueOf(workOrderIdRaw));
            EntityRespVO workOrder = workOrderStore.get(workOrderId);
            assertNotNull(workOrder);
            assertEquals("DISPATCHED", field(workOrder, "work_order_status"));
            assertEquals(TEAM_ID, Long.parseLong(String.valueOf(field(workOrder, "work_order_team"))));

            service.executeInternal("work_order", workOrderId, "claim", Map.of());
            assertEquals(LOGIN_USER, Long.parseLong(String.valueOf(
                    field(workOrderStore.get(workOrderId), "work_order_assignee"))));
            assertEquals("DISPATCHED", field(workOrderStore.get(workOrderId), "work_order_status"));

            service.executeInternal("work_order", workOrderId, "start", Map.of());
            assertEquals("IN_PROGRESS", field(workOrderStore.get(workOrderId), "work_order_status"));
            assertNotNull(field(workOrderStore.get(workOrderId), "work_order_actual_start"));

            service.executeInternal("work_order", workOrderId, "complete", Map.of(
                    "work_order_cause", "密封老化",
                    "work_order_remedy", "更换密封圈"));
            assertEquals("COMPLETED", field(workOrderStore.get(workOrderId), "work_order_status"));
            assertNotNull(field(workOrderStore.get(workOrderId), "work_order_actual_finish"));
            assertEquals("密封老化", field(workOrderStore.get(workOrderId), "work_order_cause"));
            assertEquals("更换密封圈", field(workOrderStore.get(workOrderId), "work_order_remedy"));

            verify(logWriter).appendFromTemplate(eq("maintanance"), eq(REPAIR_ID), eq("accept"),
                    eq("accepted"), any(), any());
            verify(logWriter).appendFromTemplate(eq("maintanance"), eq(REPAIR_ID), eq("dispatch"),
                    eq("dispatched"), any(), any());
            verify(logWriter).appendFromTemplate(eq("work_order"), eq(workOrderId), eq("claim"),
                    eq(""), any(), any());
            verify(logWriter).appendFromTemplate(eq("work_order"), eq(workOrderId), eq("start"),
                    eq("IN_PROGRESS"), any(), any());
            verify(logWriter).appendFromTemplate(eq("work_order"), eq(workOrderId), eq("complete"),
                    eq("COMPLETED"), any(), any());
            verify(catalogGate, atLeastOnce()).assertRecord(eq("maintanance"), anyLong());
            verify(catalogGate, atLeastOnce()).assertRecord(eq("work_order"), eq(workOrderId));
        }
    }

    private static BusinessOperationDefinition acceptDef() {
        return new BusinessOperationDefinition(
                "maintanance", "accept", "受理", "handle_status",
                List.of("submitted", "need_info"), "accepted",
                List.of(), List.of(),
                "[]",
                "[{\"rule\":\"set_now\",\"field\":\"handle_time\"}]",
                "受理 {操作人}", List.of("repair-accept"), "maintain", "");
    }

    private static BusinessOperationDefinition dispatchDef() {
        return new BusinessOperationDefinition(
                "maintanance", "dispatch", "派工", "handle_status",
                List.of("accepted"), "dispatched",
                List.of(),
                BusinessOperationDefinition.parseExtraInputs("""
                        [{"code":"workContent","name":"工作内容","required":true},
                        {"code":"teamId","name":"班组","required":true},
                        {"code":"handlingTime","name":"执行时间","required":true},
                        {"code":"assigneeUserId","name":"执行人","required":false},
                        {"code":"title","name":"标题","required":false}]
                        """),
                "[]",
                """
                        [{"rule":"create_linked_record","catalog":"work_order","modelCode":"work_order_repair",
                          "carry":{"facility_id":"facility_id","work_order_equipment":"equipment_id","work_order_fault_phenomenon":"phenomenon","work_order_repair_request":"$entityId"},
                          "fromInputs":{"work_order_content":"workContent","work_order_team":"teamId","work_order_assignee":"assigneeUserId","work_order_handle_time":"handlingTime"},
                          "set":{"work_order_status":"DISPATCHED"},"backReference":"work_order_id","nameFrom":"title"}]
                        """,
                "{handlerName} 预计于 {handlingTime}处理", List.of("repair-accept"), "maintain", "");
    }

    private static BusinessOperationDefinition claimDef() {
        return new BusinessOperationDefinition(
                "work_order", "claim", "领走", "work_order_status",
                List.of("DISPATCHED"), "",
                List.of(), List.of(),
                "[{\"rule\":\"user_in_team\",\"field\":\"work_order_assignee\",\"teamField\":\"work_order_team\",\"message\":\"只能领本班组的单\"}]",
                "[{\"rule\":\"set_current_user\",\"field\":\"work_order_assignee\"}]",
                "已由{操作人}领走", List.of("work-order-center"), "maintain", "");
    }

    private static BusinessOperationDefinition startDef() {
        return new BusinessOperationDefinition(
                "work_order", "start", "开工", "work_order_status",
                List.of("DISPATCHED"), "IN_PROGRESS",
                List.of(), List.of(),
                "[{\"rule\":\"field_is_current_user\",\"field\":\"work_order_assignee\",\"message\":\"只有执行人可以开工\"}]",
                "[{\"rule\":\"set_now\",\"field\":\"work_order_actual_start\"}]",
                "已开始维修", List.of("work-order-execute"), "maintain", "");
    }

    private static BusinessOperationDefinition completeDef() {
        return new BusinessOperationDefinition(
                "work_order", "complete", "完工", "work_order_status",
                List.of("IN_PROGRESS"), "COMPLETED",
                BusinessOperationDefinition.parseEditableFields("""
                        [{"field":"work_order_cause","required":false},
                        {"field":"work_order_remedy","required":false},
                        {"field":"work_order_labor_hours","required":false}]
                        """),
                List.of(),
                """
                        [{"rule":"field_is_current_user","field":"work_order_assignee","message":"只有执行人可以完工"},
                        {"rule":"required","field":"work_order_cause","whenFilled":["work_order_repair_request"],"message":"请填写故障原因"},
                        {"rule":"required","field":"work_order_remedy","whenFilled":["work_order_repair_request"],"message":"请填写处理措施"}]
                        """,
                "[{\"rule\":\"set_now\",\"field\":\"work_order_actual_finish\"}]",
                "维修已完工", List.of("work-order-execute"), "maintain", "");
    }

    private static EntityRespVO entity(long id, String type, Map<String, Object> fields) {
        EntityRespVO vo = new EntityRespVO();
        vo.setId(id);
        Map<String, Object> base = new HashMap<>();
        base.put("entityTypeCode", type);
        base.putAll(fields);
        vo.setBaseFields(base);
        vo.setCustomFields(new HashMap<>());
        return vo;
    }

    private static EntityRespVO copy(EntityRespVO source) {
        if (source == null) {
            return null;
        }
        EntityRespVO copy = new EntityRespVO();
        copy.setId(source.getId());
        copy.setBaseFields(new HashMap<>(
                source.getBaseFields() == null ? Map.of() : source.getBaseFields()));
        copy.setCustomFields(new HashMap<>(
                source.getCustomFields() == null ? Map.of() : source.getCustomFields()));
        return copy;
    }

    private static Object field(EntityRespVO entity, String key) {
        if (entity.getBaseFields() != null && entity.getBaseFields().containsKey(key)) {
            return entity.getBaseFields().get(key);
        }
        if (entity.getCustomFields() != null) {
            return entity.getCustomFields().get(key);
        }
        return null;
    }
}
