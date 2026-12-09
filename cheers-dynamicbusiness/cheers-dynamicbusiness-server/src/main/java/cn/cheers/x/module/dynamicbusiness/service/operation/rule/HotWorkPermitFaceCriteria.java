package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationCriterion;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import cn.cheers.x.module.dynamicbusiness.service.work.StandardWorkPermitPlan;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 动火票面提交、开工、关闭门槛。
 *
 * <p>管什么：许可证类型属于动火时，检查票面必填、现场可否动火、完工可否撤离。
 * <p>不管什么：非动火票；审批意见写入；证件编号权威。
 * <p>禁止：非动火时套用这些门槛；读路径补默认勾选。
 */
public final class HotWorkPermitFaceCriteria {

    private HotWorkPermitFaceCriteria() {
    }

    static boolean isHotWorkType(JdbcTemplate jdbcTemplate, EntityTableNameHandler tables, Long typeId) {
        if (typeId == null || typeId <= 0) {
            return false;
        }
        String typeTable = tables.resolvePhysicalTableName("permit_type");
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT name, code, required_certificate_range FROM dynamicbusiness." + typeTable
                        + " WHERE tenant_id = ? AND deleted = false AND id = ?",
                TenantContextHolder.getRequiredTenantId(), typeId);
        if (rows.isEmpty()) {
            return false;
        }
        Map<String, Object> row = rows.get(0);
        String name = OperationContext.textOf(row.get("name"));
        String code = OperationContext.textOf(row.get("code"));
        String range = OperationContext.textOf(row.get("required_certificate_range"));
        return name.startsWith("动火")
                || code.startsWith("permit-type-hot-work")
                || "动火".equals(range);
    }

    static Long typeIdOf(OperationContext context) {
        List<Long> ids = StandardWorkPermitPlan.parseIds(context.fieldValue("permit_type_id"));
        return ids.isEmpty() ? null : ids.get(0);
    }

    static boolean hasText(Object value) {
        return !OperationContext.textOf(value).isEmpty();
    }

    static boolean hasRisks(Object value) {
        if (value instanceof Collection<?> collection) {
            return collection.stream().anyMatch(item -> hasText(item));
        }
        String raw = OperationContext.textOf(value);
        return !raw.isEmpty() && !"[]".equals(raw) && !"{}".equals(raw) && !"null".equalsIgnoreCase(raw);
    }

    static boolean risksNeedOtherHarm(Object risks, Object otherHarm) {
        if (risks instanceof Collection<?> collection) {
            boolean marked = collection.stream().anyMatch(item -> "其他伤害".equals(OperationContext.textOf(item)));
            return marked && !hasText(otherHarm);
        }
        String raw = OperationContext.textOf(risks);
        return raw.contains("其他伤害") && !hasText(otherHarm);
    }

    @Component
    static class FaceReady implements OperationCriterion {
        private final JdbcTemplate jdbcTemplate;
        private final EntityTableNameHandler tableNameHandler;

        FaceReady(JdbcTemplate jdbcTemplate, EntityTableNameHandler tableNameHandler) {
            this.jdbcTemplate = jdbcTemplate;
            this.tableNameHandler = tableNameHandler;
        }

        @Override
        public String code() {
            return "hot_work_face_ready";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            Long typeId = typeIdOf(context);
            if (!isHotWorkType(jdbcTemplate, tableNameHandler, typeId)) {
                return;
            }
            if (!hasText(context.fieldValue("hot_work_location"))) {
                throw new ServiceException(400, "请填写动火地点");
            }
            if (!hasText(context.fieldValue("hot_work_method"))) {
                throw new ServiceException(400, "请填写动火方式");
            }
            if (!hasText(context.fieldValue("hot_work_matter"))) {
                throw new ServiceException(400, "请填写动火具体事项");
            }
            if (!hasText(context.fieldValue("hot_work_plan_start"))
                    || !hasText(context.fieldValue("hot_work_plan_end"))) {
                throw new ServiceException(400, "请填写动火计划时间");
            }
            if (!hasText(context.fieldValue("hot_work_operator_id"))) {
                throw new ServiceException(400, "请选择动火操作人");
            }
            if (!hasRisks(context.fieldValue("hot_work_risks"))) {
                throw new ServiceException(400, "请至少勾选一项存在的风险");
            }
            if (risksNeedOtherHarm(
                    context.fieldValue("hot_work_risks"), context.fieldValue("hot_work_other_harm"))) {
                throw new ServiceException(400, "勾选其他伤害时请写明内容");
            }
        }
    }

    @Component
    static class SiteCleared implements OperationCriterion {
        private final JdbcTemplate jdbcTemplate;
        private final EntityTableNameHandler tableNameHandler;

        SiteCleared(JdbcTemplate jdbcTemplate, EntityTableNameHandler tableNameHandler) {
            this.jdbcTemplate = jdbcTemplate;
            this.tableNameHandler = tableNameHandler;
        }

        @Override
        public String code() {
            return "hot_work_site_cleared";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            Long typeId = typeIdOf(context);
            if (!isHotWorkType(jdbcTemplate, tableNameHandler, typeId)) {
                return;
            }
            if (!"可动火".equals(OperationContext.textOf(context.fieldValue("hot_work_site_ok")))) {
                throw new ServiceException(400, "现场条件写成可动火后才能确认开工");
            }
        }
    }

    @Component
    static class EvacuateOk implements OperationCriterion {
        private final JdbcTemplate jdbcTemplate;
        private final EntityTableNameHandler tableNameHandler;

        EvacuateOk(JdbcTemplate jdbcTemplate, EntityTableNameHandler tableNameHandler) {
            this.jdbcTemplate = jdbcTemplate;
            this.tableNameHandler = tableNameHandler;
        }

        @Override
        public String code() {
            return "hot_work_evacuate_ok";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            Long typeId = typeIdOf(context);
            if (!isHotWorkType(jdbcTemplate, tableNameHandler, typeId)) {
                return;
            }
            if (!"可撤离".equals(OperationContext.textOf(context.fieldValue("hot_work_can_evacuate")))) {
                throw new ServiceException(400, "完工验收写成可撤离后才能关闭");
            }
        }
    }
}
