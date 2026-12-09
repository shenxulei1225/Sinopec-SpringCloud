package cn.cheers.x.emergency.command.service.driving;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Gcj02Test {

    @Test
    void chinaPointRoundTripsAndActuallyMoves() {
        double[] gcj = Gcj02.wgs84ToGcj02(113.625, 34.746);
        assertTrue(Math.abs(gcj[0] - 113.625) > 0.0001);
        assertTrue(Math.abs(gcj[1] - 34.746) > 0.0001);
        double[] back = Gcj02.gcj02ToWgs84(gcj[0], gcj[1]);
        assertEquals(113.625, back[0], 1e-5);
        assertEquals(34.746, back[1], 1e-5);
    }

    @Test
    void outsideChinaStaysPut() {
        double[] same = Gcj02.wgs84ToGcj02(-73.98, 40.75);
        assertEquals(-73.98, same[0]);
        assertEquals(40.75, same[1]);
    }
}
