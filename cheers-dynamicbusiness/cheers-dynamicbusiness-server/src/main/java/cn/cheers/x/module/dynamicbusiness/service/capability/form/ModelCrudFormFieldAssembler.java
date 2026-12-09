package cn.cheers.x.module.dynamicbusiness.service.capability.form;

import cn.cheers.x.module.dynamicbusiness.controller.admin.model.vo.ModelFieldGroupRespVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entitytype.EntityTypeBaseFieldDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.field.FieldDO;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityBaseFieldColumnNames;
import cn.cheers.x.module.dynamicbusiness.framework.field.StructuredFieldSemantics;
import cn.cheers.x.module.dynamicbusiness.framework.hierarchy.OrgTreeParentFieldCodes;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelFieldAssignmentDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelRelationDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.relation.RelationFieldLibraryDO;
import cn.cheers.x.module.dynamicbusiness.enums.field.FieldTypeEnum;
import cn.cheers.x.module.dynamicbusiness.framework.field.RefModelFieldConfig;
import cn.cheers.x.module.dynamicbusiness.service.capability.BusinessCategoryConstants;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 组装模型 CRUD 表单字段 JSON（供 model_crud_form_definition.crudFormFields 持久化）。
 *
 * <p>字段范围：业务类型基础字段 + 模型扩展字段；排除系统自动生成、不可编辑的元数据字段。</p>
 * <p>目录基础字段默认进每个型号的表单。目录上新建、编辑、详情都标明不显示，且本型号没有分配这一栏时，不进本型号表单。
 * 型号分配上写了是否显示时，以该型号为准。</p>
 * <p>输出结构与前端 {@code RequestBodyField} / {@code parseModelCrudFormPayload} 对齐。</p>
 */
public final class ModelCrudFormFieldAssembler {

    /** 实体/模型元数据：CRUD 表单不展示（由上下文或后端写入）。 */
    private static final Set<String> AUTO_GENERATED_FIELD_CODES = Set.of(
            "id",
            "tenantid", "tenant_id",
            "creator", "createtime", "create_time",
            "updater", "updatetime", "update_time",
            "deleted",
            "entitytypecode", "entity_type_code",
            "businesstypecode", "business_type_code",
            "modelid", "model_id",
            "customfields", "custom_fields",
            // parentId 由系统组织上级字段挂到型号后展示，不在此屏蔽
            "treepath", "tree_path",
            "sort",
            "guid",
            "attrs");

    private static final String DYNAMIC_ENTITY_PROVIDER_PREFIX = "dynamic-entity:";

    private ModelCrudFormFieldAssembler() {
    }

    /** 关联字段目标业务类型解析上下文（ref 库 / 模型关联 / 分配兜底）。 */
    public record RefResolveContext(
            Map<Long, RelationFieldLibraryDO> refLibraryById,
            Map<Long, ModelRelationDO> modelRelationById,
            Map<String, String> modelCodeToEntityTypeCode) {

        public static RefResolveContext empty() {
            return new RefResolveContext(Map.of(), Map.of(), Map.of());
        }
    }

    public static Map<String, Object> buildFormRoot(
            Long modelId,
            String entityTypeCode,
            boolean includeBaseFields,
            List<ModelFieldAssignmentDO> assigns,
            Map<Long, FieldDO> fieldById,
            Map<String, EntityTypeBaseFieldDO> baseFieldByCode,
            List<ModelFieldGroupRespVO> groups,
            RefResolveContext refResolveContext,
            Map<String, String> platformFieldLabels) {
        LinkedHashMap<String, Map<String, Object>> fieldItems = new LinkedHashMap<>();
        Set<String> addedCodes = new HashSet<>();

        putIfAbsent(fieldItems, addedCodes, buildBuiltinNameField(
                resolvePlatformLabel(platformFieldLabels, "name", "名称")));
        putIfAbsent(fieldItems, addedCodes, buildBuiltinStatusField(
                resolvePlatformLabel(platformFieldLabels, "status", "状态")));
        // 组织上级：仅当高级分类系统已挂接 parentId / TREE_PARENT 字段时，由下方基础字段/分配行进入表单

        Set<String> assignedFieldCodes = assignedFieldCodes(assigns, fieldById);
        if (includeBaseFields && baseFieldByCode != null && !baseFieldByCode.isEmpty()) {
            List<EntityTypeBaseFieldDO> sortedBaseFields = new ArrayList<>(baseFieldByCode.values());
            sortedBaseFields.sort(Comparator.comparingInt(base -> base.getSortOrder() != null ? base.getSortOrder() : 0));
            for (EntityTypeBaseFieldDO baseField : sortedBaseFields) {
                if (baseField == null || !baseField.isEnabled() || !StringUtils.hasText(baseField.getFieldCode())) {
                    continue;
                }
                String code = baseField.getFieldCode().trim();
                if (shouldSkipField(code, baseField, null)) {
                    continue;
                }
                // 目录标明三处都不显示、本型号又没分配：这一栏不属于本型号。
                if (!assignedFieldCodes.contains(code) && catalogFormHidden(baseField)) {
                    continue;
                }
                FieldDO libraryField = baseField.getLibraryFieldId() != null && fieldById != null
                        ? fieldById.get(baseField.getLibraryFieldId())
                        : null;
                putIfAbsent(
                        fieldItems,
                        addedCodes,
                        buildBaseFieldItem(entityTypeCode, baseField, libraryField, refResolveContext));
            }
        }

        List<ModelFieldAssignmentDO> sortedAssigns = new ArrayList<>(assigns != null ? assigns : List.of());
        sortedAssigns.sort(Comparator.comparingInt(a -> a.getSort() != null ? a.getSort() : 0));
        for (ModelFieldAssignmentDO assign : sortedAssigns) {
            FieldDO field = fieldById.get(assign.getFieldId());
            if (field == null || !StringUtils.hasText(field.getCode())) {
                continue;
            }
            String code = field.getCode().trim();
            EntityTypeBaseFieldDO baseField = baseFieldByCode != null ? baseFieldByCode.get(code) : null;
            if (shouldSkipField(code, baseField, field)) {
                continue;
            }
            // 基础字段先写入时通常没有 FieldDO.providerCode，REF 目标会落空；
            // 有分配行时必须用分配组装结果覆盖，否则新建下拉「暂无选项」。
            putOrReplace(
                    fieldItems,
                    addedCodes,
                    buildAssignmentField(entityTypeCode, assign, field, baseField, groups, refResolveContext));
        }
        // 点位详情要看见字段库说明。说明内容在这次详情里，不写回点位。
        appendPointFieldNote(fieldItems);

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("entityTypeCode", entityTypeCode);
        root.put("modelId", modelId);
        List<Map<String, Object>> baseFieldDefs = new ArrayList<>();
        List<Map<String, Object>> customFieldDefs = new ArrayList<>();
        for (Map<String, Object> item : fieldItems.values()) {
            if (Boolean.TRUE.equals(item.get("baseField"))) {
                baseFieldDefs.add(item);
            } else {
                customFieldDefs.add(item);
            }
        }
        root.put("baseFieldDefs", baseFieldDefs);
        root.put("customFieldDefs", customFieldDefs);
        Map<String, Object> formLayout = buildFormLayout(groups, fieldById);
        if (formLayout != null) {
            root.put("formLayout", formLayout);
        }
        return root;
    }

    /**
     * 点位型号有点编号时，详情多一行说明。
     * 用服务调用这种只读呈现，是为了保存时跳过这一行，不把说明写回点位。
     */
    private static void appendPointFieldNote(LinkedHashMap<String, Map<String, Object>> fieldItems) {
        if (!fieldItems.containsKey("point_field_code")) {
            return;
        }
        Map<String, Object> note = new LinkedHashMap<>();
        note.put("fieldCode", "collectionPointNote");
        note.put("fieldKey", "collectionPointNote");
        note.put("fieldName", "说明");
        note.put("label", "说明");
        note.put("fieldType", "TEXT");
        note.put("renderAs", "service-call");
        note.put("readOnly", Boolean.TRUE);
        note.put("required", Boolean.FALSE);
        note.put("baseField", Boolean.FALSE);
        note.put("createVisible", Boolean.FALSE);
        note.put("editVisible", Boolean.FALSE);
        note.put("detailVisible", Boolean.TRUE);
        note.put("sort", 10000);
        fieldItems.put("collectionPointNote", note);
    }

    private static boolean shouldSkipField(String fieldCode, EntityTypeBaseFieldDO baseField, FieldDO field) {
        if (!StringUtils.hasText(fieldCode)) {
            return true;
        }
        // 软删字段永不进入 CRUD 表单（即使历史数据 status 仍为 1）。
        if (baseField != null && Boolean.TRUE.equals(baseField.getDeleted())) {
            return true;
        }
        String code = fieldCode.trim();
        if ("name".equals(code) || "status".equals(code)) {
            return true;
        }
        if (isAutoGeneratedFieldCode(code)) {
            return true;
        }
        if (isAutoGeneratedByConfig(baseField)) {
            return true;
        }
        return isAutoGeneratedExtensionField(field);
    }

    private static boolean isAutoGeneratedFieldCode(String fieldCode) {
        return AUTO_GENERATED_FIELD_CODES.contains(fieldCode.trim().toLowerCase());
    }

    private static boolean isAutoGeneratedByConfig(EntityTypeBaseFieldDO baseField) {
        if (baseField == null) {
            return false;
        }
        JSONObject config = parseJsonObject(baseField.getTypeConfig());
        if (config == null || config.isEmpty()) {
            return false;
        }
        return Boolean.TRUE.equals(config.getBoolean("autoGenerate"))
                || Boolean.TRUE.equals(config.getBoolean("autoGenerated"))
                || Boolean.TRUE.equals(config.getBoolean("readOnly"));
    }

    private static boolean isAutoGeneratedExtensionField(FieldDO field) {
        if (field == null || !StringUtils.hasText(field.getType())) {
            return false;
        }
        String code = field.getCode() != null ? field.getCode().trim() : "";
        if (code.startsWith("MODEL_") && code.endsWith("_id")) {
            return true;
        }
        if (!"SYSTEM".equals(field.getSource())) {
            return false;
        }
        String description = field.getDescription();
        return StringUtils.hasText(description)
                && description.contains("系统自动创建")
                && FieldTypeEnum.isMultiEntityRef(field.getType());
    }

    private static void putIfAbsent(
            LinkedHashMap<String, Map<String, Object>> fieldItems,
            Set<String> addedCodes,
            Map<String, Object> item) {
        String code = fieldItemCode(item);
        if (code == null || addedCodes.contains(code)) {
            return;
        }
        fieldItems.put(code, item);
        addedCodes.add(code);
    }

    private static void putOrReplace(
            LinkedHashMap<String, Map<String, Object>> fieldItems,
            Set<String> addedCodes,
            Map<String, Object> item) {
        String code = fieldItemCode(item);
        if (code == null) {
            return;
        }
        fieldItems.put(code, item);
        addedCodes.add(code);
    }

    private static String fieldItemCode(Map<String, Object> item) {
        if (item == null) {
            return null;
        }
        Object key = item.get("fieldCode");
        if (key == null) {
            key = item.get("fieldKey");
        }
        if (key == null) {
            return null;
        }
        String code = String.valueOf(key).trim();
        return StringUtils.hasText(code) ? code : null;
    }

    private static String resolvePlatformLabel(Map<String, String> labels, String fieldCode, String defaultLabel) {
        if (labels == null || !StringUtils.hasText(fieldCode)) {
            return defaultLabel;
        }
        String alias = labels.get(fieldCode.trim());
        return StringUtils.hasText(alias) ? alias.trim() : defaultLabel;
    }

    private static Map<String, Object> buildBuiltinNameField(String label) {
        Map<String, Object> item = baseFieldItem("name", label, "TEXT", "input");
        item.put("required", true);
        item.put("maxLength", 200);
        item.put("sort", -100);
        item.put("groupName", "基础信息");
        item.put("groupSortOrder", 0);
        item.put("baseField", true);
        return item;
    }

    private static Map<String, Object> buildBuiltinStatusField(String label) {
        Map<String, Object> item = baseFieldItem("status", label, "NUMBER", "select");
        item.put("required", true);
        item.put("sort", -90);
        item.put("groupName", "基础信息");
        item.put("groupSortOrder", 0);
        item.put("baseField", true);
        item.put("optionsSource", Map.of(
                "kind", "static",
                "options", List.of(
                        Map.of("value", 1, "label", "启用"),
                        Map.of("value", 0, "label", "禁用"))));
        return item;
    }

    private static Map<String, Object> buildBaseFieldItem(
            String entityTypeCode,
            EntityTypeBaseFieldDO baseField,
            FieldDO libraryField,
            RefResolveContext refResolveContext) {
        String code = baseField.getFieldCode().trim();
        String fieldType = StringUtils.hasText(baseField.getDataType()) ? baseField.getDataType().trim().toUpperCase() : "TEXT";
        // 长文本落成文本列。表单仍按字段库的长文本画多行，人能看完原因、后果、处理动作。
        if (libraryField != null && "LONG_TEXT".equalsIgnoreCase(libraryField.getType())) {
            fieldType = "LONG_TEXT";
        }
        String label = StringUtils.hasText(baseField.getFieldName()) ? baseField.getFieldName() : code;
        Map<String, Object> item = baseFieldItem(code, label, fieldType, mapControl(fieldType));
        item.put("baseField", true);
        item.put("sort", baseField.getSortOrder() != null ? baseField.getSortOrder() : 0);
        item.put("groupName", "基础信息");
        item.put("groupSortOrder", 0);
        if (libraryField != null && StringUtils.hasText(libraryField.getSemanticType())) {
            item.put("semanticType", libraryField.getSemanticType().trim());
        } else if (!StructuredFieldSemantics.isPluginSlotColumn(code)) {
            String inferred = EntityBaseFieldColumnNames.inferSemanticType(code);
            if (StringUtils.hasText(inferred)) {
                item.put("semanticType", inferred);
            }
        }
        applyBaseFieldTypeConfig(item, baseField);
        applyBaseFieldTypeExtensions(item, entityTypeCode, baseField, fieldType, libraryField, refResolveContext);
        applyDefaultValue(item, baseField.getDefaultValue());
        applySameTypeTreeRender(item, code, fieldType, libraryField != null ? libraryField.getSemanticType() : null,
                entityTypeCode);
        return item;
    }

    /**
     * 同类型引用用树选（含系统组织上级与用户「引用数据」目标=本类型）：
     * <ul>
     *   <li>系统组织上级（parentId / TREE_PARENT）→ 写入实体 parentId，改后同步分类树</li>
     *   <li>用户引用数据且目标=当前类型 → 只存本字段值，不走组织层级</li>
     * </ul>
     */
    private static void applySameTypeTreeRender(
            Map<String, Object> item,
            String fieldCode,
            String fieldType,
            String semanticType,
            String entityTypeCode) {
        boolean orgParent = OrgTreeParentFieldCodes.isOrgTreeParentField(fieldCode, semanticType);
        boolean selfRefInternal = FieldTypeEnum.isEntitySelfRef(normalizeFieldType(fieldType));
        Object targetObj = item.get("targetEntityTypeCode");
        String targetCode = targetObj == null ? null : String.valueOf(targetObj).trim();
        boolean sameTypeUserRef = FieldTypeEnum.isSingleEntityRef(normalizeFieldType(fieldType))
                && FieldTypeEnum.isSameTypeRefTarget(entityTypeCode, targetCode);
        if (!orgParent && !selfRefInternal && !sameTypeUserRef) {
            return;
        }
        item.put("renderAs", "entity-parent-tree");
        if (orgParent) {
            item.put("fieldType", FieldTypeEnum.ENTITY_SELF_REF.getCode());
            item.put("semanticType", OrgTreeParentFieldCodes.SEMANTIC_TREE_PARENT);
            item.put("label", item.get("label") != null && StringUtils.hasText(String.valueOf(item.get("label")))
                    ? item.get("label")
                    : "上级");
        }
        Map<String, Object> binding = new LinkedHashMap<>();
        binding.put("businessCategory", BusinessCategoryConstants.DYNAMIC);
        binding.put("dataKind", BusinessCategoryConstants.KIND_ENTITY);
        binding.put("entityTypeCode", entityTypeCode);
        item.put("targetEntityTypeCode", entityTypeCode);
        item.put("refTarget", Map.of(
                "capabilityBinding", binding,
                "valueField", "id",
                "labelField", "name"));
    }

    private static void applyBaseFieldTypeExtensions(
            Map<String, Object> item,
            String entityTypeCode,
            EntityTypeBaseFieldDO baseField,
            String fieldType,
            FieldDO libraryField,
            RefResolveContext refResolveContext) {
        String normalizedType = normalizeFieldType(fieldType);
        boolean multiRef = FieldTypeEnum.isMultiEntityRef(normalizedType)
                || "BATCH_ENTITY_REF".equalsIgnoreCase(normalizedType)
                || codeStartsWithRel(baseField.getFieldCode());
        boolean singleRef = FieldTypeEnum.isSingleEntityRef(normalizedType) || "REFERENCE".equals(normalizedType);
        boolean selfRef = FieldTypeEnum.isEntitySelfRef(normalizedType);
        if (multiRef) {
            item.put("renderAs", "ref-picker-multi");
            item.put("valueShape", "array");
            item.put("fieldType", normalizedType);
        } else if (singleRef) {
            item.put("renderAs", "ref-picker");
            item.put("fieldType", normalizedType);
        } else if (selfRef) {
            item.put("renderAs", "entity-parent-tree");
            item.put("fieldType", normalizedType);
        }
        if (multiRef || singleRef || selfRef || FieldTypeEnum.isEntityRef(normalizedType)) {
            putEntityRefTarget(item, entityTypeCode, libraryField, null, refResolveContext,
                    baseField != null ? baseField.getFieldCode() : null);
        }
        attachIncomingRef(item, libraryField);
    }

    private static boolean codeStartsWithRel(String fieldCode) {
        return StringUtils.hasText(fieldCode) && fieldCode.trim().startsWith("REL_");
    }

    private static Map<String, Object> buildAssignmentField(
            String entityTypeCode,
            ModelFieldAssignmentDO assign,
            FieldDO field,
            EntityTypeBaseFieldDO baseField,
            List<ModelFieldGroupRespVO> groups,
            RefResolveContext refResolveContext) {
        String code = field.getCode().trim();
        String fieldType = normalizeFieldType(resolveFieldType(field, baseField));
        String libraryName = StringUtils.hasText(field.getName()) ? field.getName().trim() : code;
        String label = libraryName;
        if (StringUtils.hasText(assign.getAlias())) {
            label = assign.getAlias().trim();
        } else if (baseField != null && StringUtils.hasText(baseField.getFieldName())
                && !baseField.getFieldName().trim().equals(libraryName)) {
            label = baseField.getFieldName().trim();
        }
        Map<String, Object> item = baseFieldItem(
                code,
                label,
                fieldType,
                mapControl(fieldType));

        item.put("fieldId", field.getId());
        if ("RANGED_NUMBER".equalsIgnoreCase(fieldType)) {
            item.put("displayAs", readRangedNumberDisplay(field.getOptions()));
        }
        if (StringUtils.hasText(field.getUnit())) {
            item.put("unit", field.getUnit().trim());
        }
        item.put("required", Boolean.TRUE.equals(assign.getRequired()));
        item.put("sort", assign.getSort() != null ? assign.getSort() : 0);
        item.put("baseField", baseField != null);
        if (StringUtils.hasText(field.getSemanticType())) {
            item.put("semanticType", field.getSemanticType().trim());
        } else if (!StructuredFieldSemantics.isPluginSlotColumn(code)) {
            String inferred = EntityBaseFieldColumnNames.inferSemanticType(code);
            if (StringUtils.hasText(inferred)) {
                item.put("semanticType", inferred);
            }
        }
        if (baseField == null) {
            item.put("fieldSource", "CUSTOM");
        }

        applyValidationRules(item, assign.getValidationRules());
        if (baseField != null) {
            applyBaseFieldTypeConfig(item, baseField);
        }
        // 目录可以隐藏这一栏。本型号分配写了显示时，新建/编辑/详情以本型号为准。
        applyAssignmentFormVisibility(item, assign.getValidationRules());
        // 型号字段上的三个画面开关写在分配行。有值就盖过规则 JSON，和字段配置里的开关是同一份。
        applyAssignmentColumnVisibility(item, assign);
        applyFieldTypeExtensions(item, entityTypeCode, field, fieldType, assign, refResolveContext);
        if (FieldTypeEnum.isServiceCall(fieldType)) {
            applyServiceCall(item, field);
        }

        // 展示分组不改变基础字段或自定义字段。没被移走的基础字段仍归在基本信息。
        applyGroupMeta(item, field.getId(), groups);
        if (baseField != null && item.get("panelId") == null) {
            item.put("groupName", "基础信息");
            item.put("groupSortOrder", 0);
        }
        String defaultValue = assign.getDefaultValue();
        if (!StringUtils.hasText(defaultValue) && baseField != null) {
            defaultValue = baseField.getDefaultValue();
        }
        applyDefaultValue(item, defaultValue);
        applySameTypeTreeRender(item, code, fieldType, field.getSemanticType(), entityTypeCode);
        if ("payload_mounts".equals(code)) {
            item.put("renderAs", "payload-mounts");
            item.put("targetEntityTypeCode", entityTypeCode);
        }
        if ("MODEL_RELATION".equalsIgnoreCase(fieldType)) {
            // 控件按字段类型画型号多选。方向在字段上，不从中文名猜。
            item.put("renderAs", "model-relation");
            item.put("targetEntityTypeCode", entityTypeCode);
            if (StringUtils.hasText(field.getSemanticType())) {
                item.put("relationDirection", field.getSemanticType().trim());
            }
        }
        // 采集点没有当前值。详情这一行展示字段库里的说明，不把说明写回设备。
        attachCollectionPointDescription(item, field, assign);
        return item;
    }

    /**
     * 采集点在详情里展示字段说明。
     * 这一行只读。新建和编辑不出现。保存时不写回设备。
     */
    private static void attachCollectionPointDescription(
            Map<String, Object> item, FieldDO field, ModelFieldAssignmentDO assign) {
        if (!Boolean.TRUE.equals(assign.getCollectionPoint())) {
            return;
        }
        String description = field.getDescription() == null ? "" : field.getDescription().trim();
        if (!StringUtils.hasText(description)) {
            return;
        }
        item.put("collectionPoint", Boolean.TRUE);
        item.put("description", description);
        item.put("renderAs", "field-note");
        item.put("readOnly", Boolean.TRUE);
        item.put("createVisible", Boolean.FALSE);
        item.put("editVisible", Boolean.FALSE);
        item.put("detailVisible", Boolean.TRUE);
    }

    private static Map<String, Object> baseFieldItem(
            String fieldCode, String label, String fieldType, String renderAs) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("fieldCode", fieldCode);
        item.put("fieldKey", fieldCode);
        item.put("fieldName", label);
        item.put("label", label);
        item.put("fieldType", fieldType);
        item.put("renderAs", renderAs);
        return item;
    }

    /** 字段上的展示标识。没写时按填数字。 */
    private static String readRangedNumberDisplay(String options) {
        if (!StringUtils.hasText(options)) {
            return "value";
        }
        try {
            JSONObject object = JSON.parseObject(options);
            if (object != null && "range".equals(object.getString("display"))) {
                return "range";
            }
        } catch (RuntimeException ignored) {
            return "value";
        }
        return "value";
    }

    private static String resolveFieldType(FieldDO field, EntityTypeBaseFieldDO baseField) {
        // 长文本落成文本列。表单认字段库的长文本，画成多行。
        if (field != null && field.getType() != null && "LONG_TEXT".equalsIgnoreCase(field.getType().trim())) {
            return "LONG_TEXT";
        }
        if (baseField != null && StringUtils.hasText(baseField.getDataType())) {
            return baseField.getDataType().trim().toUpperCase();
        }
        return field.getType() != null ? field.getType().trim().toUpperCase() : "TEXT";
    }

    /**
     * 基础字段库常用缩写 {@code REF} / {@code REF_MULTI}，与字段库 {@code ENTITY_REF*} 对齐。
     */
    public static String normalizeFieldType(String fieldType) {
        if (!StringUtils.hasText(fieldType)) {
            return "TEXT";
        }
        String t = fieldType.trim().toUpperCase();
        if ("REF".equals(t)) {
            return "ENTITY_REF";
        }
        if ("REF_MULTI".equals(t)) {
            return "ENTITY_REF_MULTI";
        }
        return t;
    }

    private static String mapControl(String fieldType) {
        if (!StringUtils.hasText(fieldType)) {
            return "input";
        }
        return switch (normalizeFieldType(fieldType)) {
            case "LONG_TEXT" -> "textarea";
            case "BOOLEAN" -> "boolean";
            case "ENUM", "MULTI_SELECT" -> "select";
            case "DATE", "DATETIME", "TIMESTAMP" -> "date";
            case "ENTITY_REF", "REFERENCE" -> "ref-picker";
            case "ENTITY_REF_MULTI" -> "ref-picker-multi";
            case "ENTITY_SELF_REF" -> "entity-parent-tree";
            case "COORDINATE" -> "coordinate";
            case "RANGE" -> "number-range";
            case "RANGED_NUMBER" -> "ranged-number";
            case "MODEL_RELATION" -> "model-relation";
            case "REF_MODEL" -> "ref-model";
            case "SERVICE_CALL" -> "service-call";
            case "IMAGE" -> "image";
            default -> "input";
        };
    }

    private static void applyValidationRules(Map<String, Object> item, String validationRulesJson) {
        JSONObject rules = parseJsonObject(validationRulesJson);
        if (rules == null || rules.isEmpty()) {
            return;
        }
        copyNumberRule(item, rules, "maxLength");
        copyNumberRule(item, rules, "minLength");
        copyNumberRule(item, rules, "min");
        copyNumberRule(item, rules, "max");
        if (rules.containsKey("pattern")) {
            item.put("pattern", rules.getString("pattern"));
        }
        // 检查方式是设备类型基础字段，多选外形写在类型配置上。分配上若也写了外形，表单仍认。
        if (StringUtils.hasText(rules.getString("valueShape"))) {
            item.put("valueShape", rules.getString("valueShape").trim());
        }
    }

    /**
     * 目录基础字段三处都标明不显示。缺任何一项都不算隐藏，避免把没写配置的栏从型号表单拿掉。
     */
    private static boolean catalogFormHidden(EntityTypeBaseFieldDO baseField) {
        JSONObject config = parseJsonObject(baseField.getTypeConfig());
        if (config == null
                || !config.containsKey("createVisible")
                || !config.containsKey("editVisible")
                || !config.containsKey("detailVisible")) {
            return false;
        }
        return Boolean.FALSE.equals(config.getBoolean("createVisible"))
                && Boolean.FALSE.equals(config.getBoolean("editVisible"))
                && Boolean.FALSE.equals(config.getBoolean("detailVisible"));
    }

    private static Set<String> assignedFieldCodes(
            List<ModelFieldAssignmentDO> assigns,
            Map<Long, FieldDO> fieldById) {
        Set<String> codes = new HashSet<>();
        if (assigns == null) {
            return codes;
        }
        for (ModelFieldAssignmentDO assign : assigns) {
            if (assign == null) {
                continue;
            }
            if (StringUtils.hasText(assign.getFieldCode())) {
                codes.add(assign.getFieldCode().trim());
                continue;
            }
            if (assign.getFieldId() == null || fieldById == null) {
                continue;
            }
            FieldDO field = fieldById.get(assign.getFieldId());
            if (field != null && StringUtils.hasText(field.getCode())) {
                codes.add(field.getCode().trim());
            }
        }
        return codes;
    }

    /**
     * 型号分配里的显示开关。写在分配规则上，盖过目录基础字段的隐藏。
     */
    private static void applyAssignmentFormVisibility(Map<String, Object> item, String validationRulesJson) {
        JSONObject rules = parseJsonObject(validationRulesJson);
        if (rules == null || rules.isEmpty()) {
            return;
        }
        copyBooleanRule(item, rules, "createVisible", "create_visible");
        copyBooleanRule(item, rules, "editVisible", "edit_visible");
        copyBooleanRule(item, rules, "detailVisible", "detail_visible");
    }

    /** 分配行上的创建/编辑/详情开关。没写则保持规则 JSON 或目录上的值。 */
    private static void applyAssignmentColumnVisibility(Map<String, Object> item, ModelFieldAssignmentDO assign) {
        if (assign.getCreateVisible() != null) {
            item.put("createVisible", assign.getCreateVisible());
        }
        if (assign.getEditVisible() != null) {
            item.put("editVisible", assign.getEditVisible());
        }
        if (assign.getDetailVisible() != null) {
            item.put("detailVisible", assign.getDetailVisible());
        }
    }

    /**
     * 调用服务不往记录上写值。服务和操作记在字段 options。
     * 缺了服务或操作时，创建弹窗仍画出输入，保存后调用会拒绝。
     */
    private static void applyServiceCall(Map<String, Object> item, FieldDO field) {
        item.put("persist", false);
        JSONObject options = parseJsonObject(field != null ? field.getOptions() : null);
        if (options == null) {
            return;
        }
        String serviceCode = options.getString("serviceCode");
        String operationCode = options.getString("operationCode");
        if (StringUtils.hasText(serviceCode)) {
            item.put("serviceCode", serviceCode.trim());
        }
        if (StringUtils.hasText(operationCode)) {
            item.put("operationCode", operationCode.trim());
        }
    }

    private static void applyBaseFieldTypeConfig(Map<String, Object> item, EntityTypeBaseFieldDO baseField) {
        JSONObject config = parseJsonObject(baseField.getTypeConfig());
        if (config == null || config.isEmpty()) {
            return;
        }
        copyNumberRule(item, config, "maxLength");
        copyNumberRule(item, config, "minLength");
        copyNumberRule(item, config, "min");
        copyNumberRule(item, config, "max");
        if (config.containsKey("pattern")) {
            item.put("pattern", config.getString("pattern"));
        }
        if (config.containsKey("options")) {
            putStaticOptions(item, config.get("options"));
        }
        copyBooleanRule(item, config, "createVisible", "create_visible");
        copyBooleanRule(item, config, "editVisible", "edit_visible");
        copyBooleanRule(item, config, "detailVisible", "detail_visible");
        if (StringUtils.hasText(config.getString("valueShape"))) {
            item.put("valueShape", config.getString("valueShape").trim());
        }
        applyStepTreeHang(item, config);
    }

    /**
     * 步骤树挂载写在目录基础字段 type_config，随表单投影给前端。
     * 禁止在这里按列名发明 editorKind。
     */
    private static void applyStepTreeHang(Map<String, Object> item, JSONObject config) {
        if (!config.containsKey("editorKind") && !config.containsKey("hangableTypeCodes")) {
            return;
        }
        String editorKind = officialStepTreeEditorKind(config.getString("editorKind"));
        if (!StringUtils.hasText(editorKind)) {
            return;
        }
        List<String> hangable = new ArrayList<>();
        if (config.get("hangableTypeCodes") instanceof JSONArray arr) {
            for (int i = 0; i < arr.size(); i++) {
                String code = arr.getString(i);
                if (StringUtils.hasText(code)) {
                    hangable.add(code.trim());
                }
            }
        }
        Map<String, Object> hang = new LinkedHashMap<>();
        hang.put("hangableTypeCodes", hangable);
        hang.put("allowMixed", config.getBooleanValue("allowMixed"));
        hang.put("editorKind", editorKind);
        hang.put("packMethods", readStepTreePackMethods(config.getJSONArray("packMethods")));
        String tabEnumFieldCode = config.getString("tabEnumFieldCode");
        if (StringUtils.hasText(tabEnumFieldCode)) {
            hang.put("tabEnumFieldCode", tabEnumFieldCode.trim());
        }
        String tabCategoryTypeCode = config.getString("tabCategoryTypeCode");
        if (!StringUtils.hasText(tabEnumFieldCode) && StringUtils.hasText(tabCategoryTypeCode)) {
            hang.put("tabCategoryTypeCode", tabCategoryTypeCode.trim());
        }
        item.put("stepTreeHang", hang);
    }

    /** 历史 methods_by_means 投影成步骤树包，不保留旧名并行判定。 */
    private static String officialStepTreeEditorKind(String editorKind) {
        if (!StringUtils.hasText(editorKind)) {
            return editorKind;
        }
        String trimmed = editorKind.trim();
        if ("methods_by_means".equals(trimmed)) {
            return "step_tree_pack";
        }
        return trimmed;
    }

    private static List<Map<String, Object>> readStepTreePackMethods(JSONArray arr) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (arr == null) {
            return out;
        }
        for (int i = 0; i < arr.size(); i++) {
            JSONObject row = arr.getJSONObject(i);
            if (row == null) {
                continue;
            }
            String key = row.getString("key");
            if (!StringUtils.hasText(key)) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", key.trim());
            String label = row.getString("label");
            item.put("label", StringUtils.hasText(label) ? label.trim() : key.trim());
            out.add(item);
        }
        return out;
    }

    private static void applyFieldTypeExtensions(
            Map<String, Object> item,
            String entityTypeCode,
            FieldDO field,
            String fieldType,
            ModelFieldAssignmentDO assign,
            RefResolveContext refResolveContext) {
        String normalizedType = normalizeFieldType(fieldType);
        if (FieldTypeEnum.isMultiEntityRef(normalizedType)
                || "BATCH_ENTITY_REF".equalsIgnoreCase(normalizedType)) {
            item.put("renderAs", "ref-picker-multi");
            item.put("valueShape", "array");
            if (field.getMaxRelations() != null && field.getMaxRelations() > 0) {
                item.put("max", field.getMaxRelations());
            }
            putEntityRefTarget(item, entityTypeCode, field, assign, refResolveContext,
                    field != null ? field.getCode() : null);
        } else if (FieldTypeEnum.isSingleEntityRef(normalizedType) || "REFERENCE".equals(normalizedType)) {
            item.put("renderAs", "ref-picker");
            putEntityRefTarget(item, entityTypeCode, field, assign, refResolveContext,
                    field != null ? field.getCode() : null);
        } else if (FieldTypeEnum.isEntitySelfRef(normalizedType)) {
            item.put("renderAs", "entity-parent-tree");
            putEntityRefTarget(item, entityTypeCode, field, assign, refResolveContext,
                    field != null ? field.getCode() : null);
        }

        if (FieldTypeEnum.isRefModel(normalizedType)) {
            // 这一项不往设备上写数。新建和编辑弹窗不出现，详情按字段名画一块。
            item.put("renderAs", "ref-model");
            item.put("readOnly", true);
            item.put("createVisible", false);
            item.put("editVisible", false);
            item.put("detailVisible", true);
            RefModelFieldConfig.Value config = RefModelFieldConfig.parse(field.getOptions());
            if (config != null) {
                Map<String, Object> refModel = new LinkedHashMap<>();
                refModel.put("entityTypeCode", config.entityTypeCode());
                refModel.put("sourceModelId", config.sourceModelId());
                refModel.put("sourceFieldIds", List.of());
                item.put("refModel", refModel);
                item.put("targetEntityTypeCode", config.entityTypeCode());
            }
        }
        if ("ENUM".equals(normalizedType) && field.getOptions() != null) {
            putStaticOptions(item, field.getOptions());
        }
        if ("MULTI_SELECT".equals(normalizedType) && field.getOptions() != null) {
            putStaticOptions(item, field.getOptions());
            item.put("valueShape", "array");
        }
        attachIncomingRef(item, field);
    }

    private static void putEntityRefTarget(
            Map<String, Object> item,
            String sourceEntityTypeCode,
            FieldDO field,
            ModelFieldAssignmentDO assign,
            RefResolveContext refResolveContext) {
        putEntityRefTarget(item, sourceEntityTypeCode, field, assign, refResolveContext,
                field != null ? field.getCode() : null);
    }

    private static void putEntityRefTarget(
            Map<String, Object> item,
            String sourceEntityTypeCode,
            FieldDO field,
            ModelFieldAssignmentDO assign,
            RefResolveContext refResolveContext,
            String fieldCodeForInfer) {
        String targetEntityTypeCode = resolveRefTargetEntityTypeCode(
                sourceEntityTypeCode, field, assign, refResolveContext, fieldCodeForInfer);
        Map<String, Object> binding = new LinkedHashMap<>();
        binding.put("businessCategory", BusinessCategoryConstants.DYNAMIC);
        binding.put("dataKind", BusinessCategoryConstants.KIND_ENTITY);
        binding.put("entityTypeCode", targetEntityTypeCode);
        item.put("targetEntityTypeCode", targetEntityTypeCode);
        item.put("refTarget", Map.of(
                "capabilityBinding", binding,
                "valueField", "id",
                "labelField", "name"));
    }

    /**
     * 字段库 options 写了 incoming 时，这份引用的编号在对方记录上。
     * 本条不存对方编号。新建和编辑不出现这一格。页签打开时再按本条去找。
     */
    private static void attachIncomingRef(Map<String, Object> item, FieldDO field) {
        if (field == null || !StringUtils.hasText(field.getOptions())) {
            return;
        }
        JSONObject obj;
        try {
            obj = JSON.parseObject(field.getOptions());
        } catch (RuntimeException ex) {
            return;
        }
        if (obj == null || !Boolean.TRUE.equals(obj.getBoolean("incoming"))) {
            return;
        }
        String target = obj.getString("targetEntityTypeCode");
        if (!StringUtils.hasText(target)) {
            return;
        }
        Map<String, Object> incoming = new LinkedHashMap<>();
        incoming.put("targetEntityTypeCode", target.trim());
        String modelName = obj.getString("targetModelName");
        if (StringUtils.hasText(modelName)) {
            incoming.put("targetModelName", modelName.trim());
        }
        item.put("incomingRef", incoming);
        item.put("targetEntityTypeCode", target.trim());
        item.put("readOnly", true);
        item.put("required", false);
        item.put("createVisible", false);
        item.put("editVisible", false);
    }

    /**
     * 解析关联字段选项加载的目标业务类型。
     * <p>优先级：关联库 → 模型关联 → 分配行兜底 → <b>字段库 targetEntityType</b> → 源业务类型。
     * 字段编辑里配置的「关联数据类型」写在 FieldDO；若分配请求未带 target，不得直接退回源类型，
     * 否则新建表单会按本类型拉选项（常为空），而字段预览按字段库目标拉选项（有数据）。
     */
    static String resolveRefTargetEntityTypeCode(
            String sourceEntityTypeCode,
            FieldDO field,
            ModelFieldAssignmentDO assign,
            RefResolveContext refResolveContext) {
        return resolveRefTargetEntityTypeCode(
                sourceEntityTypeCode, field, assign, refResolveContext,
                field != null ? field.getCode() : null);
    }

    static String resolveRefTargetEntityTypeCode(
            String sourceEntityTypeCode,
            FieldDO field,
            ModelFieldAssignmentDO assign,
            RefResolveContext refResolveContext,
            String fieldCodeForInfer) {
        if (field != null
                && OrgTreeParentFieldCodes.isOrgTreeParentField(field.getCode(), field.getSemanticType())
                && StringUtils.hasText(sourceEntityTypeCode)) {
            return sourceEntityTypeCode.trim();
        }
        RefResolveContext ctx = refResolveContext != null ? refResolveContext : RefResolveContext.empty();
        if (assign != null && assign.getRefLibraryId() != null) {
            RelationFieldLibraryDO lib = ctx.refLibraryById().get(assign.getRefLibraryId());
            if (lib != null && StringUtils.hasText(lib.getRefEntityType())) {
                return lib.getRefEntityType().trim();
            }
        }
        if (assign != null && assign.getModelRelationId() != null) {
            ModelRelationDO rel = ctx.modelRelationById().get(assign.getModelRelationId());
            if (rel != null && StringUtils.hasText(rel.getTargetModelCode())) {
                String modelCode = rel.getTargetModelCode().trim();
                String targetCode = ctx.modelCodeToEntityTypeCode().get(modelCode);
                if (StringUtils.hasText(targetCode)) {
                    return targetCode.trim();
                }
            }
        }
        if (assign != null && StringUtils.hasText(assign.getTargetEntityType())) {
            return assign.getTargetEntityType().trim();
        }
        String fromField = resolveTargetEntityTypeFromField(field);
        if (StringUtils.hasText(fromField)) {
            return fromField;
        }
        String code = StringUtils.hasText(fieldCodeForInfer)
                ? fieldCodeForInfer
                : (field != null ? field.getCode() : null);
        String inferred = EntityBaseFieldColumnNames.inferRefTargetEntityType(code);
        if (StringUtils.hasText(inferred)) {
            return inferred;
        }
        return sourceEntityTypeCode;
    }

    /** 字段库 ENTITY_REF 目标：存于 providerCode = dynamic-entity:{entityTypeCode} */
    public static String resolveTargetEntityTypeFromField(FieldDO field) {
        if (field == null) {
            return null;
        }
        String providerCode = field.getProviderCode();
        if (!StringUtils.hasText(providerCode) || !providerCode.startsWith(DYNAMIC_ENTITY_PROVIDER_PREFIX)) {
            return null;
        }
        String code = providerCode.substring(DYNAMIC_ENTITY_PROVIDER_PREFIX.length()).trim();
        return StringUtils.hasText(code) ? code : null;
    }

    /** @deprecated 保留给旧单测；请使用带 FieldDO 的重载。 */
    static String resolveRefTargetEntityTypeCode(
            String sourceEntityTypeCode,
            ModelFieldAssignmentDO assign,
            RefResolveContext refResolveContext) {
        return resolveRefTargetEntityTypeCode(sourceEntityTypeCode, null, assign, refResolveContext);
    }

    private static void putStaticOptions(Map<String, Object> item, Object optionsRaw) {
        List<Map<String, Object>> options = parseOptionsList(optionsRaw);
        if (options.isEmpty()) {
            return;
        }
        item.put("optionsSource", Map.of("kind", "static", "options", options));
        item.put("renderAs", "select");
    }

    /**
     * 解析字段库 options JSON（筛选项 / 表单共用）。
     * 非法或空 → 空列表，不编造选项。
     */
    public static List<Map<String, Object>> parseOptionsListForFilter(Object optionsRaw) {
        return parseOptionsList(optionsRaw);
    }

    private static List<Map<String, Object>> parseOptionsList(Object optionsRaw) {
        List<Map<String, Object>> options = new ArrayList<>();
        if (optionsRaw == null) {
            return options;
        }
        JSONArray array;
        if (optionsRaw instanceof JSONArray jsonArray) {
            array = jsonArray;
        } else if (optionsRaw instanceof String str) {
            if (!StringUtils.hasText(str)) {
                return options;
            }
            try {
                array = JSON.parseArray(str);
            } catch (Exception ignored) {
                return options;
            }
        } else {
            return options;
        }
        if (array == null) {
            return options;
        }
        for (int i = 0; i < array.size(); i++) {
            Object element = array.get(i);
            if (!(element instanceof JSONObject obj)) {
                continue;
            }
            Object value = obj.get("value");
            if (value == null) {
                value = obj.get("code");
            }
            String label = obj.getString("label");
            if (label == null) {
                label = obj.getString("name");
            }
            if (value == null) {
                continue;
            }
            Map<String, Object> option = new LinkedHashMap<>();
            option.put("value", value);
            option.put("label", StringUtils.hasText(label) ? label : String.valueOf(value));
            String wideLabel = obj.getString("wideLabel");
            if (StringUtils.hasText(wideLabel)) {
                option.put("wideLabel", wideLabel);
            }
            Object models = obj.get("models");
            if (models != null) {
                option.put("models", models);
            }
            options.add(option);
        }
        return options;
    }

    private static void applyGroupMeta(
            Map<String, Object> item, Long fieldId, List<ModelFieldGroupRespVO> groups) {
        if (groups == null || groups.isEmpty() || fieldId == null) {
            return;
        }
        groups.sort(Comparator.comparingInt(g -> g.getSort() != null ? g.getSort() : 0));
        for (ModelFieldGroupRespVO group : groups) {
            if (group.getFields() == null) {
                continue;
            }
            for (ModelFieldGroupRespVO.FieldRefVO ref : group.getFields()) {
                if (fieldId.equals(ref.getFieldId()) && group.getId() != null) {
                    item.put("panelId", "group-" + group.getId());
                    if (StringUtils.hasText(group.getName())) {
                        item.put("groupName", group.getName());
                    }
                    List<Long> shown = longIds(ref.getExtra() == null ? null : ref.getExtra().get("displayFieldIds"));
                    item.put("refDisplayFieldIds", shown);
                    return;
                }
            }
        }
    }

    private static Map<String, Object> buildFormLayout(
            List<ModelFieldGroupRespVO> groups, Map<Long, FieldDO> fieldById) {
        if (groups == null || groups.isEmpty()) {
            return null;
        }
        List<Map<String, Object>> panels = new ArrayList<>();
        groups.sort(Comparator.comparingInt(g -> g.getSort() != null ? g.getSort() : 0));
        for (ModelFieldGroupRespVO group : groups) {
            if (group.getId() == null || !StringUtils.hasText(group.getName())) {
                continue;
            }
            List<String> fieldKeys = new ArrayList<>();
            if (group.getFields() != null) {
                group.getFields().stream()
                        .sorted(Comparator.comparingInt(r -> r.getSort() != null ? r.getSort() : 0))
                        .forEach(ref -> {
                            FieldDO field = fieldById.get(ref.getFieldId());
                            if (field != null && StringUtils.hasText(field.getCode())) {
                                fieldKeys.add(field.getCode().trim());
                            }
                        });
            }
            boolean hasChild = groups.stream().anyMatch(item -> group.getId().equals(item.getParentId()));
            // 最外层的空组不下发。有上级或有下级的空组仍下发，详情自己决定画不画。
            if (fieldKeys.isEmpty() && !hasChild && group.getParentId() == null) {
                continue;
            }
            Map<String, Object> panel = new LinkedHashMap<>();
            panel.put("id", "group-" + group.getId());
            panel.put("label", group.getName());
            panel.put("fieldKeys", fieldKeys);
            if (group.getParentId() != null) {
                panel.put("parentId", "group-" + group.getParentId());
            }
            if (group.getDisplayFieldIds() != null) {
                panel.put("displayFieldIds", group.getDisplayFieldIds());
            }
            panels.add(panel);
        }
        if (panels.isEmpty()) {
            return null;
        }
        Map<String, Object> layout = new LinkedHashMap<>();
        layout.put("kind", "tabs");
        layout.put("panels", panels);
        return layout;
    }

    private static void copyNumberRule(Map<String, Object> item, JSONObject rules, String key) {
        if (!rules.containsKey(key)) {
            return;
        }
        Number value = rules.getObject(key, Number.class);
        if (value != null) {
            item.put(key, value);
        }
    }

    private static void copyBooleanRule(
            Map<String, Object> item, JSONObject rules, String canonicalKey, String legacySnakeKey) {
        if (rules.containsKey(canonicalKey)) {
            Boolean value = rules.getObject(canonicalKey, Boolean.class);
            if (value != null) {
                item.put(canonicalKey, value);
                return;
            }
        }
        if (rules.containsKey(legacySnakeKey)) {
            Boolean value = rules.getObject(legacySnakeKey, Boolean.class);
            if (value != null) {
                item.put(canonicalKey, value);
            }
        }
    }

    private static void applyDefaultValue(Map<String, Object> item, String defaultValue) {
        if (!StringUtils.hasText(defaultValue)) {
            return;
        }
        item.put("defaultValue", defaultValue.trim());
    }

    private static List<Long> longIds(Object raw) {
        if (!(raw instanceof Iterable<?> iterable)) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (Object item : iterable) {
            if (item instanceof Number number && number.longValue() > 0 && !ids.contains(number.longValue())) {
                ids.add(number.longValue());
            }
        }
        return ids;
    }

    private static JSONObject parseJsonObject(String json) {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            return JSON.parseObject(json);
        } catch (Exception ignored) {
            return null;
        }
    }

}
