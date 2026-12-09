package cn.cheers.x.module.dynamicbusiness.dataprocess;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.EntityRepository;
import cn.cheers.x.module.dynamicbusiness.devicehistory.DeviceCollectionPointQuery;
import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmModelCodes;
import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmRuleFieldCodes;
import cn.cheers.x.module.dynamicbusiness.service.strategy.StrategyPublicationReader;
import cn.cheers.x.strategy.PublishedStrategy;
import cn.cheers.x.strategy.StrategyMatch;
import cn.cheers.x.strategy.StrategyPublication;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 读已经发布的告警域策略。
 *
 * <p>管什么：按发布结果组装「条件成立后不执行某些告警规则」的策略。</p>
 * <p>不管什么：比较读数、写告警、补建目录；运行状态/按设计抑制旧型号已废弃。</p>
 * <p>禁止：按中文名称找字段；注入 CatalogEnsure。</p>
 */
@Service
public class AlarmBehaviorSource implements AlarmBehaviorLookup {

    private static final Logger log = LoggerFactory.getLogger(AlarmBehaviorSource.class);

    private static final String MATCH_ALL = "ALL";
    private static final String MATCH_ANY = "ANY";
    private static final String MODELS_ALL = "ALL";

    private static final List<String> JUDGED_RULE_MODELS = List.of(
            AlarmModelCodes.RULE_HIGH,
            AlarmModelCodes.RULE_LOW,
            AlarmModelCodes.RULE_SWITCH);

    @Resource
    private EntityRepository entityRepository;
    @Resource
    private ModelMapper modelMapper;
    @Resource
    private DeviceCollectionPointQuery collectionPointQuery;
    @Resource
    private StrategyPublicationReader publicationReader;

    @Override
    public List<AlarmStateSetting> states() {
        // 运行状态型号已在平台迁移中停用删除，不再按名称重建。
        return List.of();
    }

    @Override
    public List<AlarmSuppression> suppressions() {
        // 按设计抑制型号已在平台迁移中停用删除。
        return List.of();
    }

    @Override
    public List<AlarmPolicy> policies() {
        List<AlarmPolicy> policies = new ArrayList<>();
        try {
            StrategyPublication publication = publicationReader.load(StrategyRecordFields.DOMAIN_ALARM);
            List<AlarmConditionCatalog.PointSentence> points = loadPointSentences();
            for (PublishedStrategy strategy : publication.strategies()) {
                if (!StrategyRecordFields.ACTION_SKIP.equals(strategy.actionMode())) {
                    continue;
                }
                List<String> tokens = new ArrayList<>();
                Set<String> models = new HashSet<>();
                boolean unscoped = false;
                for (String conditionId : strategy.conditionIds()) {
                    String token = publicationReader.conditionToken(conditionId);
                    if (token == null || token.isBlank()) {
                        continue;
                    }
                    tokens.add(token);
                    String model = scopedModel(token);
                    if (model == null) {
                        unscoped = true;
                    } else {
                        models.add(model);
                    }
                }
                if (tokens.isEmpty()) {
                    log.warn("告警策略 {} 没有条件，不参加", strategy.id());
                    continue;
                }
                Set<Long> ruleIds = new HashSet<>();
                for (String actionId : strategy.actionIds()) {
                    try {
                        ruleIds.add(Long.parseLong(actionId));
                    } catch (NumberFormatException ex) {
                        log.warn("告警策略 {} 的动作 {} 不是告警规则编号", strategy.id(), actionId);
                    }
                }
                String relation = strategy.match() == StrategyMatch.ALL ? MATCH_ALL : MATCH_ANY;
                try {
                    AlarmPolicy policy = toPolicy(tokens, relation,
                            unscoped ? List.of() : new ArrayList<>(models), ruleIds, points);
                    if (policy == null) {
                        log.warn("告警策略 {} 的条件对不上，不参加", strategy.id());
                        continue;
                    }
                    policies.add(policy);
                } catch (RuntimeException ex) {
                    log.warn("告警策略 {} 读不出来：{}", strategy.id(), ex.getMessage());
                }
            }
        } catch (ServiceException ex) {
            log.warn("告警域还没有发布：{}", ex.getMessage());
        }
        return policies;
    }

    private List<AlarmConditionCatalog.PointSentence> loadPointSentences() {
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        if (tenantId == null) {
            return List.of();
        }
        Set<String> ruled = ruledPointCodes();
        List<AlarmConditionCatalog.PointSentence> sentences = new ArrayList<>();
        for (DeviceCollectionPointQuery.BooleanReadPoint point : collectionPointQuery.listBooleanReadPoints(tenantId)) {
            if (point.fieldCode() == null || ruled.contains(point.fieldCode())) {
                continue;
            }
            AlarmPointMeaning.phrases(point.description()).forEach((side, phrase) -> sentences.add(
                    new AlarmConditionCatalog.PointSentence(
                            point.modelId(), point.modelName(), point.fieldCode(), side, point.fieldName(), phrase)));
        }
        return sentences;
    }

    private Set<String> ruledPointCodes() {
        Set<String> codes = new LinkedHashSet<>();
        for (String modelCode : JUDGED_RULE_MODELS) {
            ModelDO model = modelMapper.selectByCode(modelCode);
            if (model == null || model.getId() == null) {
                continue;
            }
            for (EntityDO rule : entityRepository.findByModelId(model.getId(), AlarmRuleFieldCodes.DIRECTORY)) {
                if (rule.getCustomFields() == null || !Integer.valueOf(1).equals(rule.getStatus())) {
                    continue;
                }
                Object value = rule.getCustomFields().get(AlarmRuleFieldCodes.POINT_CODE);
                if (value == null && rule.getDedicatedBaseFieldValues() != null) {
                    value = rule.getDedicatedBaseFieldValues().get(AlarmRuleFieldCodes.POINT_CODE);
                }
                if (value != null && !String.valueOf(value).isBlank()) {
                    codes.add(String.valueOf(value).trim());
                }
            }
        }
        return codes;
    }

    private static String scopedModel(String token) {
        if (token.startsWith("open:")) {
            String[] parts = token.split(":");
            return parts.length == 3 ? parts[1] : null;
        }
        if (token.startsWith("bit:")) {
            String[] parts = token.split(":", 4);
            return parts.length == 4 ? parts[1] : null;
        }
        return null;
    }

    private AlarmPolicy toPolicy(List<String> codes, String relation, List<String> modelValues,
                                 Set<Long> ruleIds, List<AlarmConditionCatalog.PointSentence> points) {
        List<AlarmPolicy.Clause> clauses = new ArrayList<>();
        for (String code : codes) {
            if (code.startsWith("open:")) {
                String[] parts = code.split(":");
                clauses.add(new AlarmPolicy.Clause("OPEN", Map.of(), Long.parseLong(parts[parts.length - 1])));
                continue;
            }
            Map<Long, AlarmPolicy.Expect> byModel = AlarmConditionCatalog.resolve(code, points);
            if (byModel.isEmpty()) {
                log.warn("告警策略的条件 {} 对不上，这一句不用", code);
                continue;
            }
            clauses.add(new AlarmPolicy.Clause("STATE", byModel, null));
        }
        if (clauses.isEmpty()) {
            return null;
        }
        Set<Long> modelIds = new HashSet<>();
        for (String value : modelValues) {
            if (!StringUtils.hasText(value) || MODELS_ALL.equals(value)) {
                modelIds.clear();
                break;
            }
            modelIds.add(Long.parseLong(value.trim()));
        }
        boolean allRules = ruleIds.isEmpty();
        return new AlarmPolicy(clauses, MATCH_ALL.equals(relation),
                modelIds, allRules ? Set.of() : ruleIds, allRules);
    }
}
