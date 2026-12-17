package cn.cheers.x.module.dynamicbusiness.service.quant;

import java.util.List;

/**
 * 行情中心同步进度。
 * 三行：财报、日线、总市值和行业。
 * state：running 正在写入，done 这一行已经齐，idle 还没在写。
 */
public record QuantSyncStatus(List<Lane> lanes) {

    public record Lane(
            String code,
            String label,
            int done,
            int total,
            String state,
            String currentCode,
            String currentName) {
    }
}
