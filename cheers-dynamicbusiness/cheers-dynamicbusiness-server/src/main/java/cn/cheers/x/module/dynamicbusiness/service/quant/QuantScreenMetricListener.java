package cn.cheers.x.module.dynamicbusiness.service.quant;

import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.framework.tenant.core.util.TenantUtils;
import cn.cheers.x.module.dynamicbusiness.service.computed.precompute.EntityChangeEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * 财报、总市值或日线写入后，更新这只股票上的筛选数。
 * 负责：听这一次写入，只重算这一只股票。同一只股票连续写入时，等这批写完再算一次。
 * 不管什么：不在打开选股页时计算。删除行不改股票上已有的数。
 * 禁止：筛选数自己的写入再触发一遍。写入走实体仓储，仓储不发这条事件。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QuantScreenMetricListener {

    private static final String SECURITY = "quant_security";
    private static final long QUIET_MILLIS = 4000L;

    private final QuantScreenMetricService quantScreenMetricService;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "quant-screen-metric");
        thread.setDaemon(true);
        return thread;
    });
    private final ConcurrentHashMap<Long, ScheduledFuture<?>> waiting = new ConcurrentHashMap<>();

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEntityChange(EntityChangeEvent event) {
        if (event.getEventType() == EntityChangeEvent.EventType.DELETED) {
            return;
        }
        String type = event.getEntityTypeCode() == null ? "" : event.getEntityTypeCode().trim();
        try {
            Long securityId = SECURITY.equals(type)
                    ? event.getEntityId()
                    : quantScreenMetricService.securityIdOf(type, event.getEntityId());
            if (securityId == null) {
                return;
            }
            schedule(TenantContextHolder.getTenantId(), securityId);
        } catch (RuntimeException ex) {
            log.warn("[quant-screen] 这只股票的筛选数没有排上。这次财报或日线仍然保留。原因：{}", ex.getMessage());
        }
    }

    private void schedule(Long tenantId, long securityId) {
        ScheduledFuture<?> next = scheduler.schedule(() -> refresh(tenantId, securityId), QUIET_MILLIS, TimeUnit.MILLISECONDS);
        ScheduledFuture<?> previous = waiting.put(securityId, next);
        if (previous != null) {
            previous.cancel(false);
        }
    }

    private void refresh(Long tenantId, long securityId) {
        waiting.remove(securityId);
        if (tenantId == null) {
            log.warn("[quant-screen] 没有租户，股票 {} 的筛选数没有写上", securityId);
            return;
        }
        try {
            TenantUtils.execute(tenantId, () -> quantScreenMetricService.refresh(securityId));
        } catch (RuntimeException ex) {
            log.warn("[quant-screen] 股票 {} 的筛选数没有写上。原因：{}", securityId, ex.getMessage());
        }
    }
}
