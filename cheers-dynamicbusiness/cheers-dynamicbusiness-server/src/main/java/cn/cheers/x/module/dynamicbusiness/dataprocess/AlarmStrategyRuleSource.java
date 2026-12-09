package cn.cheers.x.module.dynamicbusiness.dataprocess;

import cn.cheers.x.module.dynamicbusiness.dal.dataobject.category.CategoryDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.field.FieldDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.category.CategoryMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.field.FieldMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.EntityRepository;
import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmModelCodes;
import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmRuleFieldCodes;
import cn.cheers.x.module.dynamicbusiness.service.strategy.PointProcessingRule;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 从告警规则目录里读高限、低限、开关量上已启用的规则。
 *
 * <p>管什么：按平台型号编码与字段编码组装点位判断规则。</p>
 * <p>不管什么：写规则、比较读数、补建目录。</p>
 * <p>禁止：按中文名称找字段或型号；注入 CatalogEnsure。</p>
 */
@Service
public class AlarmStrategyRuleSource {

    private static final Logger log = LoggerFactory.getLogger(AlarmStrategyRuleSource.class);

    private static final List<String> JUDGED_MODEL_CODES = List.of(
            AlarmModelCodes.RULE_HIGH,
            AlarmModelCodes.RULE_LOW,
            AlarmModelCodes.RULE_SWITCH);

    @Resource
    private EntityRepository entityRepository;
    @Resource
    private CategoryMapper categoryMapper;
    @Resource
    private ModelMapper modelMapper;
    @Resource
    private FieldMapper fieldMapper;

    public List<PointProcessingRule> load() {
        List<Long> ids = new ArrayList<>();
        for (Long modelId : judgedModelIds()) {
            for (EntityDO listed : entityRepository.findByModelId(modelId, AlarmRuleFieldCodes.DIRECTORY)) {
                if (listed.getId() != null && Integer.valueOf(1).equals(listed.getStatus())) {
                    ids.add(listed.getId());
                }
            }
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        List<PointProcessingRule> rules = new ArrayList<>();
        for (EntityDO rule : entityRepository.findByIdsWithDedicatedBaseFields(ids, AlarmRuleFieldCodes.DIRECTORY)) {
            if (rule.getId() == null || !Integer.valueOf(1).equals(rule.getStatus())) {
                continue;
            }
            if (!isJudgedModel(rule.getModelId())) {
                continue;
            }
            rules.addAll(toRules(rule));
        }
        return rules;
    }

    private List<Long> judgedModelIds() {
        List<Long> ids = new ArrayList<>();
        for (String code : JUDGED_MODEL_CODES) {
            ModelDO model = modelMapper.selectByCode(code);
            if (model != null && model.getId() != null && !ids.contains(model.getId())) {
                ids.add(model.getId());
            }
        }
        return ids;
    }

    private boolean isJudgedModel(Long modelId) {
        if (modelId == null) {
            return false;
        }
        ModelDO model = modelMapper.selectById(modelId);
        if (model == null || model.getCode() == null) {
            return false;
        }
        return JUDGED_MODEL_CODES.contains(model.getCode());
    }

    /**
     * 旧「适用设备」策略型号已废弃。规则按型号判断，不再从策略关系表读绑定设备。
     */
    public Map<Long, Set<Long>> boundDevices() {
        return Map.of();
    }

    private List<PointProcessingRule> toRules(EntityDO row) {
        String point = text(row, AlarmRuleFieldCodes.POINT_CODE);
        String type = text(row, AlarmRuleFieldCodes.ALARM_TYPE);
        String level = text(row, AlarmRuleFieldCodes.ALARM_LEVEL);
        String deviceModel = text(row, AlarmRuleFieldCodes.DEVICE_MODEL);
        if (!StringUtils.hasText(point) || !StringUtils.hasText(type) || !StringUtils.hasText(level)
                || !StringUtils.hasText(deviceModel)) {
            log.warn("告警规则 {} 缺了点位、类型、级别或型号，不参加判断", row.getId());
            return List.of();
        }
        Long equipmentModelId = resolveEquipmentModelId(deviceModel.trim());
        if (equipmentModelId == null) {
            log.warn("告警规则 {} 的型号「{}」对不上，不参加判断", row.getId(), deviceModel);
            return List.of();
        }
        Long alarmTypeId;
        try {
            alarmTypeId = categoryIdByCode(type.trim());
        } catch (RuntimeException ex) {
            log.warn("告警规则 {} 的告警类型对不上告警目录：{}", row.getId(), ex.getMessage());
            return List.of();
        }
        String high = text(row, AlarmRuleFieldCodes.HIGH_LIMIT);
        String low = text(row, AlarmRuleFieldCodes.LOW_LIMIT);
        if (StringUtils.hasText(high) || StringUtils.hasText(low)) {
            List<PointProcessingRule> rules = new ArrayList<>();
            addBand(rules, row, point.trim(), alarmTypeId, level.trim(), equipmentModelId,
                    "GT", high, text(row, AlarmRuleFieldCodes.HIGH_RECOVER), row.getId());
            addBand(rules, row, point.trim(), alarmTypeId, level.trim(), equipmentModelId,
                    "LT", low, text(row, AlarmRuleFieldCodes.LOW_RECOVER), -row.getId());
            return rules;
        }
        String op = text(row, AlarmRuleFieldCodes.COMPARE_OP);
        String value = text(row, AlarmRuleFieldCodes.COMPARE_VALUE);
        if (!StringUtils.hasText(op) || !StringUtils.hasText(value)) {
            log.warn("告警规则 {} 没有高于、低于，也没有比较，不参加判断", row.getId());
            return List.of();
        }
        Double threshold = parse(value);
        if (threshold == null) {
            log.warn("告警规则 {} 的比较值不是数字，不参加判断", row.getId());
            return List.of();
        }
        String kind = "EQ".equals(op.trim()) && threshold == 1d
                ? PointProcessingRule.ALARM_FLAG
                : PointProcessingRule.THRESHOLD;
        return List.of(new PointProcessingRule(row.getId(), point.trim(), kind, op.trim(), threshold,
                alarmTypeId, level.trim(), null, null, equipmentModelId, null, row.getId(),
                row.getName(), fieldName(point.trim())));
    }

    private void addBand(List<PointProcessingRule> rules, EntityDO row, String point, Long alarmTypeId, String level,
                         Long modelId, String op, String value, String recoveryText, long signalKey) {
        if (!StringUtils.hasText(value)) {
            return;
        }
        Double threshold = parse(value);
        if (threshold == null) {
            log.warn("告警规则 {} 的{}不是数字，不参加判断", row.getId(), "GT".equals(op) ? "高于" : "低于");
            return;
        }
        Double recovery = StringUtils.hasText(recoveryText) ? parse(recoveryText) : null;
        if (StringUtils.hasText(recoveryText) && recovery == null) {
            log.warn("告警规则 {} 的恢复线不是数字，这一侧不自动消警", row.getId());
        }
        rules.add(new PointProcessingRule(row.getId(), point, PointProcessingRule.THRESHOLD, op, threshold,
                alarmTypeId, level, null, null, modelId, recovery, signalKey,
                row.getName(), fieldName(point)));
    }

    private Long resolveEquipmentModelId(String raw) {
        try {
            long id = Long.parseLong(raw);
            if (id > 0) {
                ModelDO byId = modelMapper.selectById(id);
                if (byId != null && byId.getId() != null) {
                    return byId.getId();
                }
            }
        } catch (NumberFormatException ignored) {
            // 不是数字就按型号编码查。
        }
        ModelDO byCode = modelMapper.selectByCode(raw);
        return byCode == null ? null : byCode.getId();
    }

    private Long categoryIdByCode(String code) {
        List<CategoryDO> rows = categoryMapper.selectByCategoryTypeCode(AlarmTypeCatalog.DIRECTORY);
        if (rows != null) {
            for (CategoryDO row : rows) {
                if (row != null && code.equals(row.getCode()) && row.getId() != null) {
                    return row.getId();
                }
            }
        }
        throw new IllegalStateException("告警目录没有类型「" + code + "」");
    }

    private String fieldName(String code) {
        if (!StringUtils.hasText(code)) {
            return "";
        }
        FieldDO field = fieldMapper.selectByCode(code);
        return field == null || field.getName() == null ? "" : field.getName().trim();
    }

    private static String text(EntityDO row, String fieldCode) {
        Map<String, Object> values = row.getDedicatedBaseFieldValues();
        Object raw = values == null ? null : values.get(fieldCode);
        if (raw == null && row.getCustomFields() != null) {
            raw = row.getCustomFields().get(fieldCode);
        }
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private static Double parse(String value) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
