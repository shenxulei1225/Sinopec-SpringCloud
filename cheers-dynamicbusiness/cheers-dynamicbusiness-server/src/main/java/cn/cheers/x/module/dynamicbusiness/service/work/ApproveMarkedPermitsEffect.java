package cn.cheers.x.module.dynamicbusiness.service.work;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationService;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationEffect;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 抢维一次性通过时，把这份方案上每种许可的草稿一起批掉。
 *
 * 管什么：按方案上已经抄下的许可证类型，找到对应草稿，交给许可自己的通过操作。
 * 不管什么：不直接改许可状态。状态只由许可上的操作写入。
 * 禁止：方案还没抄下许可证类型时自己猜要批哪几张。
 */
@Component
public class ApproveMarkedPermitsEffect implements OperationEffect {

    private static final String PERMIT_OPERATION = "approve_with_scheme";

    private final EntityTableNameHandler tableNameHandler;
    private final JdbcTemplate jdbcTemplate;
    private final BusinessOperationService businessOperationService;

    public ApproveMarkedPermitsEffect(EntityTableNameHandler tableNameHandler,
                                      JdbcTemplate jdbcTemplate,
                                      @Lazy BusinessOperationService businessOperationService) {
        this.tableNameHandler = tableNameHandler;
        this.jdbcTemplate = jdbcTemplate;
        this.businessOperationService = businessOperationService;
    }

    @Override
    public String code() {
        return "approve_marked_permits";
    }

    @Override
    public void apply(OperationContext context, OperationRuleParams params) {
        List<Long> typeIds = StandardWorkPermitPlan.parseIds(context.fieldValue("required_permit_type_ids"));
        if (typeIds.isEmpty() || context.entityId() == null) {
            return;
        }
        Map<Long, Long> drafts = draftIds(context.entityId());
        for (Long typeId : typeIds) {
            Long permitId = drafts.get(typeId);
            if (permitId == null) {
                throw new ServiceException(400, "还有许可证类型没有草稿，不能一次性通过");
            }
            businessOperationService.executeInternal("work_permit", permitId, PERMIT_OPERATION, Map.of());
        }
    }

    private Map<Long, Long> draftIds(long schemeId) {
        String table = tableNameHandler.resolvePhysicalTableName("work_permit");
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, permit_type_id FROM dynamicbusiness." + table
                        + " WHERE tenant_id = ? AND deleted = false AND scheme_id = ? AND permit_status = '草稿'",
                TenantContextHolder.getRequiredTenantId(), schemeId);
        Map<Long, Long> drafts = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            Object typeId = row.get("permit_type_id");
            if (typeId instanceof Number number) {
                drafts.put(number.longValue(), ((Number) row.get("id")).longValue());
            }
        }
        return drafts;
    }
}
