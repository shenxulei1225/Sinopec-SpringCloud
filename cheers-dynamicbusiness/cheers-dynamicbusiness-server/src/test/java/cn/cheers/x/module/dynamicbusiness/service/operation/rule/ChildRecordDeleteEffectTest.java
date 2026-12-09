package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.EntityRepository;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityDedicatedColumnService;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChildRecordDeleteEffectTest {

    private EntityRepository entityRepository;
    private EntityDedicatedColumnService dedicatedColumnService;
    private ChildRecordDeleteEffect effect;

    @BeforeEach
    void setUp() {
        entityRepository = mock(EntityRepository.class);
        dedicatedColumnService = mock(EntityDedicatedColumnService.class);
        effect = new ChildRecordDeleteEffect(entityRepository, dedicatedColumnService);
    }

    private static OperationRuleParams params() {
        return new OperationRuleParams(Map.of(
                "rule", "delete_child_records",
                "catalog", "task_execution_step",
                "linkField", "execution_record_id"));
    }

    private static OperationContext context(String operationCode) {
        return new OperationContext("task_excution_record", operationCode, 9L, 1L, false, Map.of(), Map.of());
    }

    @Test
    void apply_stagesChildrenFoundByLinkColumn() {
        when(dedicatedColumnService.resolvePhysicalColumn("task_execution_step", "execution_record_id"))
                .thenReturn("execution_record_id");
        when(entityRepository.findPageIds(any())).thenReturn(new PageResult<>(List.of(31L, 32L), 2L));
        OperationContext context = context("delete");

        effect.apply(context, params());

        assertEquals(Map.of("task_execution_step", List.of(31L, 32L)), context.childDeletes());
        ArgumentCaptor<EntityRepository.EntityQuery> query = ArgumentCaptor.forClass(EntityRepository.EntityQuery.class);
        verify(entityRepository).findPageIds(query.capture());
        assertEquals("task_execution_step", query.getValue().getEntityTypeCode());
        assertEquals(9L, query.getValue().getPhysicalFilters().get(0).value());
    }

    @Test
    void apply_linkFieldNotDedicated_rejects() {
        when(dedicatedColumnService.resolvePhysicalColumn(any(), any())).thenReturn(null);
        ServiceException ex = assertThrows(ServiceException.class, () -> effect.apply(context("delete"), params()));
        assertTrue(ex.getMessage().contains("不是专用列"));
        verify(entityRepository, never()).findPageIds(any());
    }

    @Test
    void apply_onNonDeleteOperation_rejects() {
        assertThrows(ServiceException.class, () -> effect.apply(context("submit"), params()));
        verify(entityRepository, never()).findPageIds(any());
    }
}
