package cn.cheers.x.module.dynamicbusiness.service.quant;

import java.util.List;

/**
 * 选股指标的算法。
 * 负责：和个股页同一套 14 日 RSI、简单移动平均，以及近 20 日涨跌、市盈率、市净率。
 * 不管什么：不读库，不写库。
 * 禁止：净利润为 0 或没有净利润时写出市盈率。均线根数不够时写出一个数。
 */
public final class QuantScreenMetricMath {

    private static final int RSI_PERIOD = 14;

    private QuantScreenMetricMath() {
    }

    /** 最后一天的 RSI。收盘不足 15 根时为空。 */
    public static Double rsi(List<Double> closes) {
        if (closes == null || closes.size() <= RSI_PERIOD) {
            return null;
        }
        double gain = 0;
        double loss = 0;
        for (int index = 1; index <= RSI_PERIOD; index++) {
            double change = closes.get(index) - closes.get(index - 1);
            if (change >= 0) {
                gain += change;
            } else {
                loss -= change;
            }
        }
        gain /= RSI_PERIOD;
        loss /= RSI_PERIOD;
        Double last = rsiValue(gain, loss);
        for (int index = RSI_PERIOD + 1; index < closes.size(); index++) {
            double change = closes.get(index) - closes.get(index - 1);
            double up = change > 0 ? change : 0;
            double down = change < 0 ? -change : 0;
            gain = (gain * (RSI_PERIOD - 1) + up) / RSI_PERIOD;
            loss = (loss * (RSI_PERIOD - 1) + down) / RSI_PERIOD;
            last = rsiValue(gain, loss);
        }
        return last;
    }

    /** 最后一天的简单移动平均。根数不够时为空。 */
    public static Double simpleMovingAverage(List<Double> closes, int period) {
        if (closes == null || period < 1 || closes.size() < period) {
            return null;
        }
        double sum = 0;
        for (int index = closes.size() - period; index < closes.size(); index++) {
            sum += closes.get(index);
        }
        return sum / period;
    }

    /** 近 20 日涨跌，单位是百分数。不足 21 根收盘时为空。 */
    public static Double changePercent(List<Double> closes) {
        if (closes == null || closes.size() < 21) {
            return null;
        }
        double base = closes.get(closes.size() - 21);
        double last = closes.get(closes.size() - 1);
        if (!(base > 0)) {
            return null;
        }
        return (last / base - 1) * 100;
    }

    /** 市盈率。总市值和净利润都按元。净利润为负时得到负市盈率。净利润为 0 或没有净利润时为空。 */
    public static Double pe(Double marketCap, Double profit) {
        if (marketCap == null || profit == null || profit == 0d) {
            return null;
        }
        return marketCap / profit;
    }

    /** 市净率。净资产不大于 0 时为空。 */
    public static Double pb(Double marketCap, Double equity) {
        if (marketCap == null || equity == null || !(equity > 0)) {
            return null;
        }
        return marketCap / equity;
    }

    private static Double rsiValue(double gain, double loss) {
        if (loss == 0) {
            return 100d;
        }
        return 100 - 100 / (1 + gain / loss);
    }
}
