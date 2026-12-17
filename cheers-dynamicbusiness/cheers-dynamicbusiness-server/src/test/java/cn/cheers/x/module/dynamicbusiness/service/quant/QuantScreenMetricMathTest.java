package cn.cheers.x.module.dynamicbusiness.service.quant;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class QuantScreenMetricMathTest {

    @Test
    void negativeProfitWritesNegativePe() {
        assertNull(QuantScreenMetricMath.pe(100d, 0d));
        assertEquals(-10d, QuantScreenMetricMath.pe(100d, -10d));
        assertEquals(10d, QuantScreenMetricMath.pe(100d, 10d));
    }

    @Test
    void movingAverageNeedsEnoughCloses() {
        assertNull(QuantScreenMetricMath.simpleMovingAverage(List.of(1d, 2d), 20));
        List<Double> closes = new ArrayList<>();
        for (int index = 1; index <= 20; index++) {
            closes.add((double) index);
        }
        assertEquals(10.5d, QuantScreenMetricMath.simpleMovingAverage(closes, 20));
    }

    @Test
    void changeUsesTheCloseTwentyOneBarsAgo() {
        List<Double> closes = new ArrayList<>();
        for (int index = 0; index < 21; index++) {
            closes.add(index == 0 ? 10d : 11d);
        }
        assertEquals(10d, QuantScreenMetricMath.changePercent(closes), 0.000001d);
    }
}
