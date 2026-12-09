package cn.cheers.x.module.dynamicbusiness.dataprocess;

import cn.cheers.x.module.dynamicbusiness.service.alarm.AlarmRuleFieldCodes;
import cn.cheers.x.module.dynamicbusiness.service.computed.precompute.EntityChangeEvent;
import cn.cheers.x.module.dynamicbusiness.service.strategy.StrategyRuleVersion;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 策略或告警规则保存并提交之后，让数据处理重新读规则。
 *
 * <p>管什么：识别策略目录与告警规则目录的提交事件，抬高规则版本号。</p>
 * <p>不管什么：写策略、在保存事务里读规则。</p>
 * <p>禁止：依赖 CatalogEnsure 常量。</p>
 */
@Component
public class AlarmStrategyRuleVersionListener {

    @Resource
    private StrategyRuleVersion strategyRuleVersion;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterStrategySaved(EntityChangeEvent event) {
        if (event != null && (StrategyRecordFields.DIRECTORY.equals(event.getEntityTypeCode())
                || AlarmRuleFieldCodes.DIRECTORY.equals(event.getEntityTypeCode()))) {
            strategyRuleVersion.bump();
        }
    }
}
