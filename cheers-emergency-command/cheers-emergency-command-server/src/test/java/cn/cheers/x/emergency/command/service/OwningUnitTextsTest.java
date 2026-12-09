package cn.cheers.x.emergency.command.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OwningUnitTextsTest {

    @Test
    void sameUnitFromSegmentAndStation() {
        assertEquals("所属单位是厦门作业区。",
                OwningUnitTexts.explain("厦门作业区", null, "厦门作业区", null));
    }

    @Test
    void segmentWithoutOrganization() {
        assertEquals("这条管线段还没有所属组织，定不出所属单位。",
                OwningUnitTexts.explain(null, "这条管线段还没有所属组织，定不出所属单位。", null, null));
    }

    @Test
    void twoUnitsStaySideBySide() {
        assertEquals("管线段的所属单位是厦门作业区。场站的所属单位是金桥作业区。",
                OwningUnitTexts.explain("厦门作业区", null, "金桥作业区", null));
    }
}
