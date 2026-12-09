package cn.cheers.x.module.dynamicbusiness.service.work;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JobSafetyAnalysisTest {

    @Test
    void lineWithThreePartsCanSubmit() {
        assertTrue(JobSafetyAnalysis.hasStepHazardAndControl("测气体|可燃气体聚集|低于下限才进入"));
    }

    @Test
    void missingControlCannotSubmit() {
        assertFalse(JobSafetyAnalysis.hasStepHazardAndControl("测气体|可燃气体聚集|"));
    }

    @Test
    void jsonRowCanSubmit() {
        assertTrue(JobSafetyAnalysis.hasStepHazardAndControl(
                "[{\"step\":\"焊接\",\"hazard\":\"火花\",\"control\":\"办动火许可\"}]"));
    }

    @Test
    void emptyCannotSubmit() {
        assertFalse(JobSafetyAnalysis.hasStepHazardAndControl(""));
        assertFalse(JobSafetyAnalysis.hasStepHazardAndControl(null));
    }
}
