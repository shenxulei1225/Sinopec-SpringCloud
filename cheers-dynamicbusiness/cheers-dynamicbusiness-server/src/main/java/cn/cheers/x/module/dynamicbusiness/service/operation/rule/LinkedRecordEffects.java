package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityCreateReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityUpdateReqVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityService;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationService;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationEffect;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 关联记录效果：在另一本目录新建、改写，或代提交一个业务操作。
 *
 * 速查：
 * - create_linked_record：catalog, modelCode, carry, fromInputs, set, backReference?, nameFrom?
 * - update_linked_record：catalog, idField, set, appendTrace?, skipWhen?
 * - submit_linked_operation：catalog, idField, operationCode, passInputs?
 *
 * 不管什么：本记录字段的简单赋值（见 StandardEffects）。
 * 禁止：在这里按目录写死业务分支；缺型号或缺目标编号时猜一个。
 */
public final class LinkedRecordEffects {

    private static final DateTimeFormatter TRACE_STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Set<String> BASE_KEYS = Set.of(
            "entityTypeCode", "modelId", "model_id", "name", "status", "code",
            "facility_id", "domain", "parentId", "parent_id", "description", "guid");
    private static final String ENTITY_ID_TOKEN = "$entityId";

    private LinkedRecordEffects() {
    }

    @Component
    static class CreateLinkedRecord implements OperationEffect {
        private final EntityService entityService;
        private final ModelMapper modelMapper;

        CreateLinkedRecord(EntityService entityService, ModelMapper modelMapper) {
            this.entityService = entityService;
            this.modelMapper = modelMapper;
        }

        @Override
        public String code() {
            return "create_linked_record";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            String catalog = params.text("catalog");
            ModelDO model = modelMapper.selectByCode(params.text("modelCode"));
            if (model == null || Boolean.TRUE.equals(model.getDeleted())) {
                throw new ServiceException(400, params.message("找不到要创建的型号"));
            }
            Map<String, Object> base = new LinkedHashMap<>();
            Map<String, Object> custom = new LinkedHashMap<>();
            base.put("entityTypeCode", catalog);
            base.put("modelId", model.getId());
            base.put("status", 1);
            putMapped(context, params.textMap("carry"), true, base, custom);
            putMapped(context, params.textMap("fromInputs"), false, base, custom);
            params.textMap("set").forEach((field, value) -> putField(base, custom, field, value));
            String nameFrom = params.optionalText("nameFrom");
            if (nameFrom != null) {
                String name = OperationContext.textOf(context.inputValue(nameFrom));
                if (name.isEmpty()) {
                    name = OperationContext.textOf(context.fieldValue(nameFrom));
                }
                if (StringUtils.hasText(name)) {
                    base.put("name", name);
                }
            }
            if (!StringUtils.hasText(OperationContext.textOf(base.get("name")))) {
                base.put("name", catalog + "-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
            }
            EntityCreateReqVO create = new EntityCreateReqVO();
            create.setRegistryCode(catalog);
            create.setBaseFields(base);
            create.setCustomFields(custom);
            Long newId = entityService.create(create);
            String backReference = params.optionalText("backReference");
            if (backReference != null) {
                context.stage(backReference, newId);
            }
        }
    }

    @Component
    static class UpdateLinkedRecord implements OperationEffect {
        private final EntityService entityService;

        UpdateLinkedRecord(EntityService entityService) {
            this.entityService = entityService;
        }

        @Override
        public String code() {
            return "update_linked_record";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            String catalog = params.text("catalog");
            Long targetId = parseId(context.fieldValue(params.text("idField")));
            if (targetId == null) {
                throw new ServiceException(400, params.message("没有关联记录可改"));
            }
            EntityRespVO target = entityService.get(targetId, catalog);
            if (target == null) {
                throw new ServiceException(400, params.message("关联记录不存在"));
            }
            Map<String, Object> fields = merged(target);
            for (Map.Entry<String, String> skip : params.textMap("skipWhen").entrySet()) {
                if (skip.getValue().equals(OperationContext.textOf(fields.get(skip.getKey())))) {
                    return;
                }
            }
            Map<String, Object> base = new LinkedHashMap<>(
                    target.getBaseFields() == null ? Map.of() : target.getBaseFields());
            Map<String, Object> custom = new LinkedHashMap<>(
                    target.getCustomFields() == null ? Map.of() : target.getCustomFields());
            base.put("entityTypeCode", catalog);
            params.textMap("set").forEach((field, raw) -> {
                Object value = resolveSetValue(context, raw);
                putField(base, custom, field, value);
            });
            String appendTrace = params.optionalText("appendTrace");
            if (appendTrace != null) {
                String previous = OperationContext.textOf(custom.get(appendTrace));
                if (previous.isEmpty()) {
                    previous = OperationContext.textOf(base.get(appendTrace));
                }
                String configured = params.optionalText("traceLine");
                if (configured == null) {
                    configured = params.message("业务操作回写");
                }
                String body = OperationContext.textOf(resolveSetValue(context, configured));
                String line = LocalDateTime.now().format(TRACE_STAMP) + " " + body;
                String next = previous.isEmpty() ? line : previous + "\n" + line;
                putField(base, custom, appendTrace, next);
            }
            EntityUpdateReqVO update = new EntityUpdateReqVO();
            update.setId(targetId);
            update.setRegistryCode(catalog);
            update.setBaseFields(base);
            update.setCustomFields(custom);
            entityService.updateByOperation(update);
        }
    }

    @Component
    static class SubmitLinkedOperation implements OperationEffect {
        private final BusinessOperationService businessOperationService;

        SubmitLinkedOperation(@Lazy BusinessOperationService businessOperationService) {
            this.businessOperationService = businessOperationService;
        }

        @Override
        public String code() {
            return "submit_linked_operation";
        }

        @Override
        public void apply(OperationContext context, OperationRuleParams params) {
            String catalog = params.text("catalog");
            Long targetId = parseId(context.fieldValue(params.text("idField")));
            if (targetId == null) {
                throw new ServiceException(400, params.message("没有关联记录可操作"));
            }
            Map<String, Object> pass = new LinkedHashMap<>();
            params.textMap("passInputs").forEach((targetInput, source) -> {
                Object fromInput = context.inputValue(source);
                Object value = fromInput != null ? fromInput : context.fieldValue(source);
                pass.put(targetInput, value);
            });
            businessOperationService.execute(catalog, targetId, params.text("operationCode"), pass);
        }
    }

    private static void putMapped(OperationContext context, Map<String, String> mapping, boolean fromField,
                                  Map<String, Object> base, Map<String, Object> custom) {
        mapping.forEach((targetField, source) -> {
            Object value;
            if (ENTITY_ID_TOKEN.equals(source)) {
                // 关联字段要带类型和编号，不能只写数字。
                Map<String, Object> ref = new LinkedHashMap<>();
                ref.put("entityTypeCode", context.entityTypeCode());
                ref.put("id", context.entityId());
                value = ref;
            } else if (fromField) {
                value = context.fieldValue(source);
            } else {
                value = context.inputValue(source);
            }
            if (value != null && !OperationContext.textOf(value).isEmpty()) {
                putField(base, custom, targetField, value);
            }
        });
    }

    private static void putField(Map<String, Object> base, Map<String, Object> custom, String field, Object value) {
        if (BASE_KEYS.contains(field)) {
            base.put(field, value);
            custom.remove(field);
        } else {
            custom.put(field, value);
            base.remove(field);
        }
    }

    private static Object resolveSetValue(OperationContext context, String raw) {
        if (!StringUtils.hasText(raw)) {
            return raw;
        }
        if (raw.startsWith("$input:")) {
            return context.inputValue(raw.substring("$input:".length()));
        }
        if (raw.startsWith("$field:")) {
            return context.fieldValue(raw.substring("$field:".length()));
        }
        return raw;
    }

    private static Map<String, Object> merged(EntityRespVO entity) {
        Map<String, Object> merged = new LinkedHashMap<>();
        if (entity.getCustomFields() != null) {
            merged.putAll(entity.getCustomFields());
        }
        if (entity.getBaseFields() != null) {
            merged.putAll(entity.getBaseFields());
        }
        return merged;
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
