package cn.cheers.x.module.dynamicbusiness.service.entity.version;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VersionPublishPlanTest {

    @Test
    void publishUnpublishedTargetClearsTheOtherPublishedVersion() {
        List<VersionPublishPlan.Step> steps = VersionPublishPlan.publish(2L, List.of(
                new VersionPublishPlan.Row(1L, "PUBLISHED"),
                new VersionPublishPlan.Row(2L, "UNPUBLISHED")));

        assertEquals(List.of(
                new VersionPublishPlan.Step(1L, "unpublish"),
                new VersionPublishPlan.Step(2L, "publish")), steps);
    }

    @Test
    void publishDoesNothingWhenTheTargetIsAlreadyTheOnlyPublishedVersion() {
        List<VersionPublishPlan.Step> steps = VersionPublishPlan.publish(1L, List.of(
                new VersionPublishPlan.Row(1L, "PUBLISHED"),
                new VersionPublishPlan.Row(2L, "UNPUBLISHED")));

        assertEquals(List.of(), steps);
    }

    @Test
    void publishOnlyClearsExtraPublishedVersionsWhenTheTargetIsAlreadyPublished() {
        List<VersionPublishPlan.Step> steps = VersionPublishPlan.publish(1L, List.of(
                new VersionPublishPlan.Row(1L, "PUBLISHED"),
                new VersionPublishPlan.Row(2L, "PUBLISHED")));

        assertEquals(List.of(new VersionPublishPlan.Step(2L, "unpublish")), steps);
    }

    @Test
    void unpublishOnlyTouchesPublishedVersions() {
        List<VersionPublishPlan.Step> steps = VersionPublishPlan.unpublish(List.of(
                new VersionPublishPlan.Row(1L, "PUBLISHED"),
                new VersionPublishPlan.Row(2L, "UNPUBLISHED")));

        assertEquals(List.of(new VersionPublishPlan.Step(1L, "unpublish")), steps);
    }
}
