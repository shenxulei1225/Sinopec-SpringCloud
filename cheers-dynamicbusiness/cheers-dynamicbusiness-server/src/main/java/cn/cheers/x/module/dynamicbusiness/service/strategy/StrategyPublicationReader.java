package cn.cheers.x.module.dynamicbusiness.service.strategy;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.EntityRepository;
import cn.cheers.x.module.dynamicbusiness.dataprocess.StrategyRecordFields;
import cn.cheers.x.strategy.PublishedStrategy;
import cn.cheers.x.strategy.StrategyCombine;
import cn.cheers.x.strategy.StrategyMatch;
import cn.cheers.x.strategy.StrategyPublication;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 从动态业务读出某个域已经发布的策略。
 *
 * <p>管什么：把通用策略型号上的记录收成判定模块要的发布包。</p>
 * <p>不管什么：不判定，不执行动作，不读告警策略旧型号。</p>
 * <p>禁止：缺列或缺域记录时编一个默认域；按中文名称找字段。</p>
 */
@Service
public class StrategyPublicationReader {

    @Resource
    private ModelMapper modelMapper;
    @Resource
    private EntityRepository entityRepository;

    public StrategyPublication load(String domainCode) {
        if (domainCode == null || domainCode.isBlank()) {
            throw new ServiceException(400, "没有指定域");
        }
        ModelDO model = modelMapper.selectByCode(StrategyRecordFields.MODEL);
        if (model == null || model.getId() == null
                || !StrategyRecordFields.DIRECTORY.equals(model.getEntityTypeCode())) {
            throw new ServiceException(400, "通用策略还没有准备好");
        }
        List<EntityDO> rows = entityRepository.findByModelId(model.getId(), StrategyRecordFields.DIRECTORY);
        EntityDO domain = null;
        List<PublishedStrategy> strategies = new ArrayList<>();
        for (EntityDO row : rows) {
            if (row == null || row.getId() == null || !Integer.valueOf(1).equals(row.getStatus())) {
                continue;
            }
            String kind = text(row, StrategyRecordFields.KIND);
            if (StrategyRecordFields.KIND_DOMAIN.equals(kind) && domainCode.equals(row.getCode())) {
                domain = row;
                continue;
            }
            if (!StrategyRecordFields.KIND_STRATEGY.equals(kind)) {
                continue;
            }
            if (!domainCode.equals(text(row, StrategyRecordFields.DOMAIN_CODE))) {
                continue;
            }
            strategies.add(new PublishedStrategy(
                    row.getId(),
                    row.getName(),
                    true,
                    row.getSort() == null ? 0 : row.getSort(),
                    matchOf(text(row, StrategyRecordFields.MATCH)),
                    values(row, StrategyRecordFields.CONDITION_IDS),
                    text(row, StrategyRecordFields.ACTION_MODE),
                    values(row, StrategyRecordFields.ACTION_IDS)));
        }
        if (domain == null) {
            throw new ServiceException(400, "域「" + domainCode + "」还没有发布");
        }
        return new StrategyPublication(
                domainCode,
                combineOf(text(domain, StrategyRecordFields.COMBINE)),
                values(domain, StrategyRecordFields.ALLOWED_MODES),
                strategies);
    }

    private static StrategyMatch matchOf(String raw) {
        if ("ALL".equals(raw)) {
            return StrategyMatch.ALL;
        }
        if ("ANY".equals(raw)) {
            return StrategyMatch.ANY;
        }
        return null;
    }

    private static StrategyCombine combineOf(String raw) {
        if ("FIRST".equals(raw)) {
            return StrategyCombine.FIRST;
        }
        if ("ALL".equals(raw)) {
            return StrategyCombine.ALL;
        }
        return null;
    }

    /** 返回平台字段编码本身。调用方传入的已是 strategy_* 编码。 */
    public String fieldCode(String code) {
        if (code == null || code.isBlank()) {
            throw new ServiceException(400, "策略字段编码为空");
        }
        return code.trim();
    }

    /**
     * 条件项上写下的判定编号。策略勾的是条件项的记录编号，告警调用方用这个编号判断点位或告警是否成立。
     * 传入的已经是 open: 或 bit: 时原样返回。记录不存在就返回空。
     */
    public String conditionToken(String conditionId) {
        if (conditionId == null || conditionId.isBlank()) {
            return "";
        }
        String raw = conditionId.trim();
        if (raw.startsWith("open:") || raw.startsWith("bit:") || raw.startsWith("state:")) {
            return raw;
        }
        long id;
        try {
            id = Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            return "";
        }
        EntityDO row = entityRepository.findById(id, StrategyRecordFields.DIRECTORY);
        if (row == null) {
            return "";
        }
        return text(row, StrategyRecordFields.CONDITION_IDS);
    }

    private static List<String> values(EntityDO row, String fieldCode) {
        Object value = raw(row, fieldCode);
        if (value instanceof Collection<?> collection) {
            List<String> ids = new ArrayList<>();
            for (Object item : collection) {
                if (item == null) {
                    continue;
                }
                if (item instanceof Map<?, ?> map && map.get("id") != null) {
                    ids.add(String.valueOf(map.get("id")).trim());
                    continue;
                }
                String text = String.valueOf(item).trim();
                if (!text.isEmpty()) {
                    ids.add(text);
                }
            }
            return ids;
        }
        return splitIds(value == null ? "" : String.valueOf(value));
    }

    private static Object raw(EntityDO row, String fieldCode) {
        if (row.getDedicatedBaseFieldValues() != null) {
            Object dedicated = row.getDedicatedBaseFieldValues().get(fieldCode);
            if (dedicated != null) {
                return dedicated;
            }
        }
        if (row.getCustomFields() == null || fieldCode == null) {
            return null;
        }
        return row.getCustomFields().get(fieldCode);
    }

    private static String text(EntityDO row, String fieldCode) {
        Object value = raw(row, fieldCode);
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static List<String> splitIds(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        List<String> ids = new ArrayList<>();
        for (String part : raw.split("[\\n,，、]")) {
            String id = part.trim();
            if (!id.isEmpty()) {
                ids.add(id);
            }
        }
        return ids;
    }
}
