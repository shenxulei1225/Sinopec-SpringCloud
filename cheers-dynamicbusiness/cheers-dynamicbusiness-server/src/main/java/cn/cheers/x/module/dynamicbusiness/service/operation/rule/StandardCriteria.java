package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;
import cn.cheers.x.module.dynamicbusiness.service.category.CategoryUserRelationService;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationCriterion;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 标准条件：平台提供、带参数的业务操作条件。任何目录都可以在业务操作的 criteria 里选用，不用写代码。
 *
 * 速查（rule → 参数 → 不满足时）：
 * - required：field → 这个字段没填
 * - empty：field → 这个字段填了（例如内部人员不能再填外部人员编号）
 * - value_in：field, values → 字段值不在列出的几项里；field 写 $input:编码 时核对这次提交的输入
 * - input_matches_field：input, field → 用户这次填的那项和记录上的字段不一致（例如提交的工单不是这张报修派出的）
 * - unique：fields, activeDateField? → 本目录另有一条记录这几个字段都相同（可只比日期列不早于今天的记录）
 * - reference_exists：field, catalog → 字段里填的编号在那本目录里找不到；字段空着不核对
 * - related_record_exists：catalog, match, equals?, activeDateField? → 那本目录里找不到对得上的记录
 * - user_in_team：field（人员）, teamField（班组）→ 当前登录人或字段里的人都不在班组里
 * - field_is_current_user：field → 字段不是当前登录人
 * - datetime_not_passed：field → 字段时间早于现在（已过期）
 * 所有条件都认 when、whenFilled（列出的字段都非空才核对）和 message。
 *
 * 不管什么：只有代码才能算的检查（例如问外部服务），那些写在业务模块里登记成计算检查。
 * 禁止：在这里按目录编码写分支。
 */
public final class StandardCriteria {

    private StandardCriteria() {
    }

    @Component
    static class Required implements OperationCriterion {
        @Override
        public String code() {
            return "required";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            String field = params.text("field");
            if (OperationContext.textOf(context.fieldValue(field)).isEmpty()) {
                throw new ServiceException(400, params.message("请填写" + field));
            }
        }
    }

    @Component
    static class Empty implements OperationCriterion {
        @Override
        public String code() {
            return "empty";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            String field = params.text("field");
            if (!OperationContext.textOf(context.fieldValue(field)).isEmpty()) {
                throw new ServiceException(400, params.message(field + "不能填写"));
            }
        }
    }

    @Component
    static class ValueIn implements OperationCriterion {
        private static final String INPUT_PREFIX = "$input:";

        @Override
        public String code() {
            return "value_in";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            String field = params.text("field");
            String value = field.startsWith(INPUT_PREFIX)
                    ? OperationContext.textOf(context.inputValue(field.substring(INPUT_PREFIX.length())))
                    : OperationContext.textOf(context.fieldValue(field));
            if (!params.textList("values").contains(value)) {
                throw new ServiceException(400, params.message(field + "只能是" + params.textList("values")));
            }
        }
    }

    @Component
    static class InputMatchesField implements OperationCriterion {
        @Override
        public String code() {
            return "input_matches_field";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            String submitted = OperationContext.textOf(context.inputValue(params.text("input")));
            String stored = OperationContext.textOf(context.fieldValue(params.text("field")));
            if (submitted.isEmpty() || !submitted.equals(stored)) {
                throw new ServiceException(400, params.message("提交的内容和这条记录对不上"));
            }
        }
    }

    @Component
    static class Unique implements OperationCriterion {
        private final CatalogRecordCounter counter;

        Unique(CatalogRecordCounter counter) {
            this.counter = counter;
        }

        @Override
        public String code() {
            return "unique";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            Map<String, String> values = new LinkedHashMap<>();
            for (String field : params.textList("fields")) {
                values.put(field, OperationContext.textOf(context.fieldValue(field)));
            }
            if (values.isEmpty()) {
                throw params.configError("fields 不能为空");
            }
            int others = counter.count(context.entityTypeCode(), values, context.entityId(),
                    params.optionalText("activeDateField"));
            if (others > 0) {
                throw new ServiceException(400, params.message("已经有一条相同的记录"));
            }
        }
    }

    @Component
    static class ReferenceExists implements OperationCriterion {
        private final CatalogRecordCounter counter;

        ReferenceExists(CatalogRecordCounter counter) {
            this.counter = counter;
        }

        @Override
        public String code() {
            return "reference_exists";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            String value = OperationContext.textOf(context.fieldValue(params.text("field")));
            if (value.isEmpty()) {
                return;
            }
            String message = params.message("所选记录不存在");
            long id;
            try {
                id = Long.parseLong(value);
            } catch (NumberFormatException ex) {
                throw new ServiceException(400, message);
            }
            if (!counter.exists(params.text("catalog"), id)) {
                throw new ServiceException(400, message);
            }
        }
    }

    @Component
    static class RelatedRecordExists implements OperationCriterion {
        private final CatalogRecordCounter counter;

        RelatedRecordExists(CatalogRecordCounter counter) {
            this.counter = counter;
        }

        @Override
        public String code() {
            return "related_record_exists";
        }

        /** match：那本目录的列 → 本记录的字段；equals：那本目录的列 → 固定值。 */
        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            Map<String, String> values = new LinkedHashMap<>();
            params.textMap("match").forEach((targetColumn, sourceField) ->
                    values.put(targetColumn, OperationContext.textOf(context.fieldValue(sourceField))));
            values.putAll(params.textMap("equals"));
            if (values.isEmpty()) {
                throw params.configError("match 和 equals 不能都为空");
            }
            int found = counter.count(params.text("catalog"), values, null, params.optionalText("activeDateField"));
            if (found == 0) {
                throw new ServiceException(400, params.message("没有找到对应的记录"));
            }
        }
    }

    /**
     * 当前登录人或 field 里的人，必须在 teamField 班组的成员名单里。
     * field 空着时只核当前登录人。
     */
    @Component
    static class UserInTeam implements OperationCriterion {
        private final CategoryUserRelationService categoryUserRelationService;

        UserInTeam(CategoryUserRelationService categoryUserRelationService) {
            this.categoryUserRelationService = categoryUserRelationService;
        }

        @Override
        public String code() {
            return "user_in_team";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            Long teamId = parseId(context.fieldValue(params.text("teamField")));
            if (teamId == null) {
                throw new ServiceException(400, params.message("请先选择班组"));
            }
            List<Long> members = categoryUserRelationService.listUserIds(teamId);
            Long loginUserId = SecurityFrameworkUtils.getLoginUserId();
            Long fieldUserId = parseId(context.fieldValue(params.text("field")));
            boolean loginOk = loginUserId != null && members != null && members.contains(loginUserId);
            boolean fieldOk = fieldUserId != null && members != null && members.contains(fieldUserId);
            if (!loginOk && !fieldOk) {
                throw new ServiceException(400, params.message("只能指定这个班组里的人"));
            }
        }
    }

    @Component
    static class FieldIsCurrentUser implements OperationCriterion {
        @Override
        public String code() {
            return "field_is_current_user";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            Long loginUserId = SecurityFrameworkUtils.getLoginUserId();
            if (loginUserId == null) {
                throw new ServiceException(403, params.message("请先登录"));
            }
            Long fieldUserId = parseId(context.fieldValue(params.text("field")));
            if (!loginUserId.equals(fieldUserId)) {
                throw new ServiceException(400, params.message("只有本人可以做这个操作"));
            }
        }
    }

    /**
     * 字段里的日期时间必须还没过。早于现在则拒绝，默认提示「已过期」。
     */
    @Component
    static class DatetimeNotPassed implements OperationCriterion {
        private static final List<DateTimeFormatter> FORMATS = List.of(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
                DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        @Override
        public String code() {
            return "datetime_not_passed";
        }

        @Override
        public void check(OperationContext context, OperationRuleParams params) {
            String field = params.text("field");
            String raw = OperationContext.textOf(context.fieldValue(field));
            if (raw.isEmpty()) {
                throw new ServiceException(400, params.message("请填写" + field));
            }
            LocalDateTime value = parseDateTime(raw);
            if (value == null) {
                throw new ServiceException(400, params.message(field + "不是有效时间"));
            }
            if (value.isBefore(LocalDateTime.now())) {
                throw new ServiceException(400, params.message("已过期"));
            }
        }

        private static LocalDateTime parseDateTime(String raw) {
            String text = raw.trim().replace('T', ' ');
            for (DateTimeFormatter formatter : FORMATS) {
                try {
                    return LocalDateTime.parse(text, formatter);
                } catch (DateTimeParseException ignored) {
                    // 换下一种常见写法。
                }
            }
            return null;
        }
    }

    private static Long parseId(Object value) {
        String text = OperationContext.textOf(value);
        if (text.isEmpty()) {
            return null;
        }
        try {
            long id = Long.parseLong(text);
            return id > 0 ? id : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
