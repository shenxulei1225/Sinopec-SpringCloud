package cn.cheers.x.emergency.command.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EmergencyUnitAnchorTest {

    @Test
    void configuredUnitWinsWhateverTheNodeIsNamed() {
        var found = EmergencyOrgLevels.nearest(List.of(
                new EmergencyOrgLevels.Mark(86L, "所属单位"),
                new EmergencyOrgLevels.Mark(82L, "公司"),
                new EmergencyOrgLevels.Mark(68L, "集团")
        ));
        assertEquals(86L, EmergencyUnitAnchor.choose(
                found.get(EmergencyOrgLevels.UNIT), found.get(EmergencyOrgLevels.COMPANY), found.get(EmergencyOrgLevels.GROUP)));
    }

    @Test
    void companyItselfWhenNothingSitsUnderIt() {
        assertEquals(70L, EmergencyUnitAnchor.choose(null, 70L, 68L));
    }

    @Test
    void aNodeWithoutALevelIsSkipped() {
        var found = EmergencyOrgLevels.nearest(List.of(
                new EmergencyOrgLevels.Mark(86L, ""),
                new EmergencyOrgLevels.Mark(82L, "分公司")
        ));
        assertNull(found.get(EmergencyOrgLevels.UNIT));
        assertNull(EmergencyUnitAnchor.choose(null, null, null));
    }
}
