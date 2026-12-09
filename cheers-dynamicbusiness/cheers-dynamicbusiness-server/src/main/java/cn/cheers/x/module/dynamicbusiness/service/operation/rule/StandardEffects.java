package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelFieldAssignmentDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelFieldAssignmentMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.EntityRepository;
import cn.cheers.x.module.dynamicbusiness.service.action.ActionFieldCodes;
import cn.cheers.x.module.dynamicbusiness.service.action.execution.ActionExecutionRequest;
import cn.cheers.x.module.dynamicbusiness.service.action.execution.ActionExecutionService;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationEffect;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 标准效果：平台提供、带参数的业务操作效果。任何目录都可以在业务操作的 effects 里选用，不用写代码。
 *
 * 速查（rule → 参数 → 写什么）：
 * - set_now：field → 这个字段写成现在的时间（例如受理时记下受理时间）
 * - set_value：field, value → 这个字段写成固定值
 * - set_current_user：field → 这个字段写成当前登录人编号
 * - copy_input：input, field → 用户这次填的那项写进这个字段（例如驳回说明给报修人看）
 * - model_default：field, required?, values?, onlyWhenModelChanged? → 这个字段写成所选型号上该字段的默认值，
 *   用户在表单里填的不算数（例如证书的准许作业由证书类型定）
 * - append_field_line：field, line → 在字段原有内容后追加一行「时间 + 句子」；
 *   line 里的 {操作人} 换成登录人昵称，其它 {编码} 换成这次提交的同名输入
 * - invoke_action：actionId 或 actionCode → 把本条记录当作目标，向执行动作运行时排队一次执行
 *   （ActionExecutionService.submit，异步由 ActionExecutionWorker 消费）；
 *   可选 templateCode，会连同当前登录人 userId、记录 name 放进执行参数（平台通知动作用）
 * - start_approval：见 StartApprovalEffect（发起 Flowable 审批）
 * 所有效果都认 when、whenFilled 和 message。
 *
 * 不管什么：建别的记录、改关联目录（见 LinkedRecordEffects）；同步等执行动作跑完。
 * 禁止：在这里按目录编码写分支；取不到值时编一个；绕过 ActionExecutionService 直接调协议。
 */
public final class StandardEffects {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter LINE_STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final java.util.regex.Pattern PLACEHOLDER = java.util.regex.Pattern.compile("\\{([^{}]+)}");

    private StandardEffects() {
    }

    @Component
    static class SetNow implements OperationEffect {
        @Override
        public String code() {
            return "set_now";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            context.stage(params.text("field"), DATE_TIME.format(LocalDateTime.now()));
        }
    }

    @Component
    static class SetValue implements OperationEffect {
        @Override
        public String code() {
            return "set_value";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            // value 允许空串，用来清空执行人这类字段。
            String value = params.optionalText("value");
            context.stage(params.text("field"), value == null ? "" : value);
        }
    }

    @Component
    static class SetCurrentUser implements OperationEffect {
        @Override
        public String code() {
            return "set_current_user";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            Long userId = SecurityFrameworkUtils.getLoginUserId();
            if (userId == null) {
                throw new ServiceException(403, params.message("请先登录"));
            }
            context.stage(params.text("field"), userId);
        }
    }

    /** 用户没填这一项时写成空，表示这次没有说明。 */
    @Component
    static class CopyInput implements OperationEffect {
        @Override
        public String code() {
            return "copy_input";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            context.stage(params.text("field"), OperationContext.textOf(context.inputValue(params.text("input"))));
        }
    }

    /**
     * 参数：
     * - required：型号上没写默认值时拒绝；不写则写成空
     * - values：默认值必须是其中一项，否则拒绝
     * - onlyWhenModelChanged：只在新建或换了型号时写；修改但没换型号时保持原值
     */
    @Component
    static class ModelDefault implements OperationEffect {
        private final ModelMapper modelMapper;
        private final ModelFieldAssignmentMapper assignmentMapper;

        ModelDefault(ModelMapper modelMapper, ModelFieldAssignmentMapper assignmentMapper) {
            this.modelMapper = modelMapper;
            this.assignmentMapper = assignmentMapper;
        }

        @Override
        public String code() {
            return "model_default";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            if (params.flag("onlyWhenModelChanged") && !context.isCreate() && !context.modelChanged()) {
                return;
            }
            String field = params.text("field");
            ModelDO model = context.modelId() == null ? null : modelMapper.selectById(context.modelId());
            if (model == null || Boolean.TRUE.equals(model.getDeleted())) {
                throw new ServiceException(400, "请先选择型号");
            }
            ModelFieldAssignmentDO assignment = assignmentMapper.selectByModelCodeAndFieldCode(model.getCode(), field);
            String value = assignment == null ? "" : OperationContext.textOf(assignment.getDefaultValue());
            String message = params.message("所选型号没有写「" + field + "」的默认值");
            if (value.isEmpty() && params.flag("required")) {
                throw new ServiceException(400, message);
            }
            List<String> allowed = params.textList("values");
            if (!value.isEmpty() && !allowed.isEmpty() && !allowed.contains(value)) {
                throw new ServiceException(400, message);
            }
            context.stage(field, value.isEmpty() ? null : value);
        }
    }

    /**
     * 在指定字段后追加一行带时间戳的说明。
     * 句子模板里的 {操作人} 用当前登录人昵称；其它 {编码} 用这次提交的同名输入。
     */
    @Component
    static class AppendFieldLine implements OperationEffect {
        @Override
        public String code() {
            return "append_field_line";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            String field = params.text("field");
            String body = renderLine(params.text("line"), context);
            String previous = OperationContext.textOf(context.fieldValue(field));
            String line = LocalDateTime.now().format(LINE_STAMP) + " " + body;
            context.stage(field, previous.isEmpty() ? line : previous + "\n" + line);
        }

        private static String renderLine(String template, OperationContext context) {
            java.util.regex.Matcher matcher = PLACEHOLDER.matcher(template);
            StringBuilder out = new StringBuilder();
            while (matcher.find()) {
                String key = matcher.group(1).trim();
                String value;
                if ("操作人".equals(key)) {
                    String nickname = SecurityFrameworkUtils.getLoginUserNickname();
                    value = nickname == null ? "" : nickname.trim();
                } else {
                    value = OperationContext.textOf(context.inputValue(key));
                }
                matcher.appendReplacement(out, java.util.regex.Matcher.quoteReplacement(value));
            }
            matcher.appendTail(out);
            return out.toString().trim();
        }
    }

    /**
     * 业务操作做完后调用一个执行动作。
     * 参数：actionId（优先）或 actionCode（在 action 目录里按编码找）。
     * 目标固定为本条记录；facility_id 取记录上的 facility_id（没有则 0）。
     * 写入待执行队列后立即返回，不在这里等现场执行结束。
     */
    @Component
    static class InvokeAction implements OperationEffect {
        private final ActionExecutionService actionExecutionService;
        private final EntityRepository entityRepository;

        InvokeAction(ActionExecutionService actionExecutionService, EntityRepository entityRepository) {
            this.actionExecutionService = actionExecutionService;
            this.entityRepository = entityRepository;
        }

        @Override
        public String code() {
            return "invoke_action";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            if (context.entityId() == null || context.entityId() <= 0) {
                throw new ServiceException(400, params.message("新建阶段不能调用执行动作"));
            }
            long actionId = resolveActionId(params);
            long facilityId = parseFacilityId(context.fieldValue("facility_id"));
            String key = "operation:" + context.entityTypeCode() + ":" + context.entityId()
                    + ":" + context.operationCode() + ":" + actionId + ":"
                    + LocalDateTime.now().format(DATE_TIME);
            java.util.Map<String, Object> executionParams = new java.util.LinkedHashMap<>();
            Long userId = SecurityFrameworkUtils.getLoginUserId();
            if (userId != null) {
                executionParams.put("userId", userId);
            }
            String templateCode = params.optionalText("templateCode");
            if (templateCode != null) {
                executionParams.put("templateCode", templateCode);
            }
            String name = OperationContext.textOf(context.fieldValue("name"));
            if (!name.isEmpty()) {
                executionParams.put("name", name);
            }
            actionExecutionService.submit(new ActionExecutionRequest(
                    key,
                    "business_operation",
                    context.entityTypeCode() + ":" + context.entityId() + ":" + context.operationCode(),
                    facilityId,
                    actionId,
                    context.entityTypeCode(),
                    context.entityId(),
                    executionParams));
        }

        private long resolveActionId(OperationRuleParams params) {
            String actionIdText = params.optionalText("actionId");
            if (actionIdText != null) {
                try {
                    long id = Long.parseLong(actionIdText);
                    if (id > 0) {
                        return id;
                    }
                } catch (NumberFormatException ignored) {
                    throw new ServiceException(400, params.message("actionId 不是有效编号"));
                }
            }
            String actionCode = params.optionalText("actionCode");
            if (actionCode == null) {
                throw new ServiceException(400, params.message("请配置 actionId 或 actionCode"));
            }
            EntityDO action = entityRepository.findByExactCode(ActionFieldCodes.ENTITY_TYPE_CODE, actionCode);
            if (action == null || action.getId() == null) {
                throw new ServiceException(400, params.message("找不到编码为 " + actionCode + " 的执行动作"));
            }
            return action.getId();
        }

        private static long parseFacilityId(Object value) {
            if (value instanceof Number number) {
                return Math.max(0L, number.longValue());
            }
            String text = OperationContext.textOf(value);
            if (text.isEmpty()) {
                return 0L;
            }
            try {
                return Math.max(0L, Long.parseLong(text));
            } catch (NumberFormatException ignored) {
                return 0L;
            }
        }
    }
}
