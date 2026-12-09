package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationCriterion;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import cn.cheers.x.module.dynamicbusiness.service.work.JobSafetyAnalysis;
import cn.cheers.x.module.dynamicbusiness.service.work.PermitHolderCheck;
import cn.cheers.x.module.dynamicbusiness.service.work.StandardWorkPermitPlan;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 标准作业、作业许可和现场记录上，引用的许可证类型对不对。
 *
 * 管什么：标准作业引用的许可证类型必须是目录里的记录；提交许可时持证人证书要有效；保存现场记录时要挂已批准的许可。
 * 不管什么：不从步骤文字推断类型，不改状态。
 */
public final class WorkPermitKindCriteria {

    private WorkPermitKindCriteria() {
    }

    @Component
    static class PermitTypeRefs implements OperationCriterion {
        private final CatalogRecordCounter counter;

        PermitTypeRefs(CatalogRecordCounter counter) {
            this.counter = counter;
        }

        @Override
        public String code() {
            return "permit_type_refs";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            for (Long typeId : StandardWorkPermitPlan.parseIds(context.fieldValue(params.text("field")))) {
                if (!counter.exists("permit_type", typeId)) {
                    throw new ServiceException(400, "所选许可证类型不存在");
                }
            }
        }
    }

    @Component
    static class QualifiedPermitHolders implements OperationCriterion {
        private final PermitHolderCheck permitHolderCheck;

        QualifiedPermitHolders(PermitHolderCheck permitHolderCheck) {
            this.permitHolderCheck = permitHolderCheck;
        }

        @Override
        public String code() {
            return "qualified_permit_holders";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            List<Long> typeIds = StandardWorkPermitPlan.parseIds(context.fieldValue("permit_type_id"));
            if (typeIds.size() != 1) {
                throw new ServiceException(400, "请选择许可证类型");
            }
            permitHolderCheck.requireQualified(
                    permitHolderCheck.certificateRange(typeIds.get(0)),
                    context.fieldValue("permit_holders"));
        }
    }

    @Component
    static class ApprovedPermitForRecord implements OperationCriterion {
        private final JdbcTemplate jdbcTemplate;
        private final EntityTableNameHandler tableNameHandler;

        ApprovedPermitForRecord(JdbcTemplate jdbcTemplate, EntityTableNameHandler tableNameHandler) {
            this.jdbcTemplate = jdbcTemplate;
            this.tableNameHandler = tableNameHandler;
        }

        @Override
        public String code() {
            return "approved_permit_for_record";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            List<Long> permitIds = StandardWorkPermitPlan.parseIds(context.fieldValue("work_permit_id"));
            if (permitIds.size() != 1) {
                throw new ServiceException(400, "请挂上已经批准的作业许可");
            }
            String requiredRange = StandardWorkPermitPlan.certificateRangeForRecord(
                    OperationContext.textOf(context.fieldValue("record_kind")));
            String permitTable = tableNameHandler.resolvePhysicalTableName("work_permit");
            String typeTable = tableNameHandler.resolvePhysicalTableName("permit_type");
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM dynamicbusiness." + permitTable + " p"
                            + " JOIN dynamicbusiness." + typeTable + " t ON t.id = p.permit_type_id AND t.deleted = false"
                            + " WHERE p.tenant_id = ? AND p.deleted = false AND p.id = ? AND p.permit_status = '已许可'"
                            + " AND (? = '' OR t.required_certificate_range = ?)",
                    Integer.class,
                    TenantContextHolder.getRequiredTenantId(), permitIds.get(0), requiredRange, requiredRange);
            if (count == null || count == 0) {
                String message = requiredRange.isEmpty()
                        ? "这张作业许可还没有批准"
                        : "这条记录要挂已经批准、证书范围是" + requiredRange + "的许可";
                throw new ServiceException(400, message);
            }
        }
    }

    /**
     * 提交许可前，工作安全分析每一行都要有步骤、危险和控制。
     * 缺一行或有一行没写全，许可停在草稿。
     */
    @Component
    static class JobSafetyAnalysisReady implements OperationCriterion {

        @Override
        public String code() {
            return "jsa_ready";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            if (!JobSafetyAnalysis.hasStepHazardAndControl(context.fieldValue("jsa_steps"))) {
                throw new ServiceException(400, "请先写下工作安全分析，每一行都要有步骤、危险和控制");
            }
        }
    }
}
