package cn.cheers.x.module.dynamicbusiness.service.action;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.intelligentanalysis.api.IntelligentAnalysisApi;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelFieldAssignmentDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelFieldAssignmentMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ActionOperationRulesTest {

    private static final OperationRuleParams NO_PARAMS = new OperationRuleParams(Map.of("rule", "action_model_valid"));

    private IntelligentAnalysisApi intelligentAnalysisApi;
    private ModelMapper modelMapper;
    private ModelFieldAssignmentMapper modelFieldAssignmentMapper;
    private ActionModelValidCriterion criterion;

    @BeforeEach
    void setUp() {
        intelligentAnalysisApi = mock(IntelligentAnalysisApi.class);
        when(intelligentAnalysisApi.requireAvailable(41L)).thenReturn(CommonResult.success(true));
        modelMapper = mock(ModelMapper.class);
        modelFieldAssignmentMapper = mock(ModelFieldAssignmentMapper.class);
        ActionModelDomainResolver resolver = new ActionModelDomainResolver(modelMapper, modelFieldAssignmentMapper);
        criterion = new ActionModelValidCriterion(resolver, intelligentAnalysisApi);
    }

    @Test
    void intelligentAnalysisAction_requiresAvailableCapability() {
        when(modelMapper.selectById(2L)).thenReturn(actionModel(2L, "action_intelligent_analysis"));
        when(modelFieldAssignmentMapper.selectByModelCodeAndFieldCode(
                "action_intelligent_analysis", ActionFieldCodes.ACTION_DOMAIN))
                .thenReturn(domainAssignment("INTELLIGENT_ANALYSIS"));
        assertThrows(ServiceException.class, () -> criterion.check(create(2L, new HashMap<>()), NO_PARAMS));

        criterion.check(create(2L, new HashMap<>(Map.of(ActionFieldCodes.ANALYSIS_CAPABILITY_ID, 41L))), NO_PARAMS);

        verify(intelligentAnalysisApi).requireAvailable(41L);
    }

    @Test
    void deviceAction_cannotCarryAnalysisCapability() {
        when(modelMapper.selectById(1L)).thenReturn(actionModel(1L, "action_device"));
        when(modelFieldAssignmentMapper.selectByModelCodeAndFieldCode(
                "action_device", ActionFieldCodes.ACTION_DOMAIN))
                .thenReturn(domainAssignment("DEVICE"));
        assertThrows(ServiceException.class, () -> criterion.check(create(1L, new HashMap<>(Map.of(
                ActionFieldCodes.ANALYSIS_CAPABILITY_ID, 41L))), NO_PARAMS));
        verify(intelligentAnalysisApi, never()).requireAvailable(41L);
    }

    @Test
    void executableAction_requiresDomainDefaultFromFieldAssignment() {
        when(modelMapper.selectById(1L)).thenReturn(actionModel(1L, "action_device"));

        assertThrows(ServiceException.class, () -> criterion.check(create(1L, new HashMap<>()), NO_PARAMS));
    }

    @Test
    void nonAnalysisAction_rejectsCapabilityLeftOnStoredRecord() {
        when(modelMapper.selectById(1L)).thenReturn(actionModel(1L, "action_device"));
        when(modelFieldAssignmentMapper.selectByModelCodeAndFieldCode(
                "action_device", ActionFieldCodes.ACTION_DOMAIN))
                .thenReturn(domainAssignment("DEVICE"));
        OperationContext changedModel = new OperationContext("action", "update", 9L, 1L, true,
                new HashMap<>(), Map.of(ActionFieldCodes.ANALYSIS_CAPABILITY_ID, 41L));

        assertThrows(ServiceException.class, () -> criterion.check(changedModel, NO_PARAMS));
    }

    @Test
    void updateWithoutModelChange_skipsCheck() {
        OperationContext context = new OperationContext("action", "update", 9L, 1L, false,
                new HashMap<>(), Map.of());

        criterion.check(context, NO_PARAMS);

        verifyNoInteractions(modelMapper);
    }

    private static OperationContext create(Long modelId, Map<String, Object> submitted) {
        return new OperationContext("action", "create", null, modelId, false, submitted, Map.of());
    }

    private static ModelDO actionModel(Long id, String code) {
        ModelDO model = new ModelDO();
        model.setId(id);
        model.setCode(code);
        model.setEntityTypeCode("action");
        model.setDeleted(false);
        return model;
    }

    private static ModelFieldAssignmentDO domainAssignment(String value) {
        ModelFieldAssignmentDO assignment = new ModelFieldAssignmentDO();
        assignment.setFieldCode(ActionFieldCodes.ACTION_DOMAIN);
        assignment.setDefaultValue(value);
        return assignment;
    }
}
