package cn.cheers.x.module.dynamicbusiness.service.work;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StandardWorkPermitPlanTest {

    @Test
    void emptyReferenceMeansNoPermit() {
        assertTrue(StandardWorkPermitPlan.parseIds(null).isEmpty());
        assertTrue(StandardWorkPermitPlan.parseIds(List.of()).isEmpty());
        assertTrue(StandardWorkPermitPlan.unionIds(List.of(List.of(), List.of())).isEmpty());
    }

    @Test
    void sameTypeOnceAndKeepsFirstOrder() {
        List<Long> ids = StandardWorkPermitPlan.unionIds(List.of(
                StandardWorkPermitPlan.parseIds(List.of(
                        Map.of("entityTypeCode", "permit_type", "id", 3),
                        Map.of("id", 1))),
                StandardWorkPermitPlan.parseIds(List.of(1L, 2L))));
        assertEquals(List.of(3L, 1L, 2L), ids);
    }

    @Test
    void weldingRecordNeedsHotWorkCertificateRange() {
        assertEquals("动火", StandardWorkPermitPlan.certificateRangeForRecord("焊接"));
        assertEquals("动火", StandardWorkPermitPlan.certificateRangeForRecord("焊缝检测"));
        assertEquals("", StandardWorkPermitPlan.certificateRangeForRecord("开挖"));
    }
}
