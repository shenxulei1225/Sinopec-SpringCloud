package cn.cheers.x.alarm.framework.cache;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import cn.cheers.x.alarm.dal.dataobject.AlarmRuleDO;
import cn.cheers.x.alarm.dal.dataobject.LinkageRuleDO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 告警查询缓存服务
 * 
 * <p>缓存告警规则和联动规则，减少规则匹配时查库。告警记录本身在告警目录，这里不缓存。</p>
 * <p>
 * <ul>
 *   <li>启用规则缓存 - 减少规则匹配时的数据库查询</li>
 *   <li>联动规则缓存 - 减少联动执行时的数据库查询</li>
 * </ul>
 * </p>
 *
 * @author 告警管理模块
 */
@Service
@Slf4j
public class AlarmQueryCacheService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    // ========== 启用规则缓存 ==========

    /**
     * 获取启用的告警规则缓存
     *
     * @return 启用的告警规则列表，缓存未命中返回 null
     */
    @SuppressWarnings("unchecked")
    public List<AlarmRuleDO> getEnabledAlarmRulesCache() {
        try {
            String json = stringRedisTemplate.opsForValue().get(AlarmCacheConstants.ALARM_RULES_ENABLED_KEY);
            if (StrUtil.isNotBlank(json)) {
                log.debug("[getEnabledAlarmRulesCache] 缓存命中");
                return JSONUtil.toList(json, AlarmRuleDO.class);
            }
        } catch (Exception e) {
            log.warn("[getEnabledAlarmRulesCache] 获取缓存失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 设置启用的告警规则缓存
     *
     * @param rules 启用的告警规则列表
     */
    public void setEnabledAlarmRulesCache(List<AlarmRuleDO> rules) {
        try {
            String json = JSONUtil.toJsonStr(rules);
            stringRedisTemplate.opsForValue().set(AlarmCacheConstants.ALARM_RULES_ENABLED_KEY, json, 
                    AlarmCacheConstants.RULES_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
            log.debug("[setEnabledAlarmRulesCache] 设置缓存成功: count={}", rules.size());
        } catch (Exception e) {
            log.warn("[setEnabledAlarmRulesCache] 设置缓存失败: {}", e.getMessage());
        }
    }

    /**
     * 清除告警规则缓存
     */
    public void clearAlarmRulesCache() {
        try {
            stringRedisTemplate.delete(AlarmCacheConstants.ALARM_RULES_ENABLED_KEY);
            log.debug("[clearAlarmRulesCache] 清除缓存成功");
        } catch (Exception e) {
            log.warn("[clearAlarmRulesCache] 清除缓存失败: {}", e.getMessage());
        }
    }

    // ========== 联动规则缓存 ==========

    /**
     * 获取启用的联动规则缓存
     *
     * @return 启用的联动规则列表，缓存未命中返回 null
     */
    @SuppressWarnings("unchecked")
    public List<LinkageRuleDO> getEnabledLinkageRulesCache() {
        try {
            String json = stringRedisTemplate.opsForValue().get(AlarmCacheConstants.LINKAGE_RULES_ENABLED_KEY);
            if (StrUtil.isNotBlank(json)) {
                log.debug("[getEnabledLinkageRulesCache] 缓存命中");
                return JSONUtil.toList(json, LinkageRuleDO.class);
            }
        } catch (Exception e) {
            log.warn("[getEnabledLinkageRulesCache] 获取缓存失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 设置启用的联动规则缓存
     *
     * @param rules 启用的联动规则列表
     */
    public void setEnabledLinkageRulesCache(List<LinkageRuleDO> rules) {
        try {
            String json = JSONUtil.toJsonStr(rules);
            stringRedisTemplate.opsForValue().set(AlarmCacheConstants.LINKAGE_RULES_ENABLED_KEY, json, 
                    AlarmCacheConstants.RULES_CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
            log.debug("[setEnabledLinkageRulesCache] 设置缓存成功: count={}", rules.size());
        } catch (Exception e) {
            log.warn("[setEnabledLinkageRulesCache] 设置缓存失败: {}", e.getMessage());
        }
    }

    /**
     * 清除联动规则缓存
     */
    public void clearLinkageRulesCache() {
        try {
            stringRedisTemplate.delete(AlarmCacheConstants.LINKAGE_RULES_ENABLED_KEY);
            log.debug("[clearLinkageRulesCache] 清除缓存成功");
        } catch (Exception e) {
            log.warn("[clearLinkageRulesCache] 清除缓存失败: {}", e.getMessage());
        }
    }

}
