package cn.cheers.x.module.dynamicbusiness.service.entity.version;

import java.util.ArrayList;
import java.util.List;

/**
 * 同一业务编码下，发布和撤回要依次对哪些记录调用哪条业务操作。
 *
 * <p>管什么：算出调用顺序。同一时刻最多一个已发布版本。</p>
 * <p>不管什么：真正改发布状态（由业务操作写入）。</p>
 * <p>禁止：在这里直接改字段。</p>
 */
final class VersionPublishPlan {

    static final String PUBLISH = "publish";
    static final String UNPUBLISH = "unpublish";
    private static final String STATUS_PUBLISHED = "PUBLISHED";

    private VersionPublishPlan() {
    }

    record Row(long id, String publishStatus) {
    }

    /** 对这一条记录调用这一条业务操作。 */
    record Step(long id, String operationCode) {
    }

    /**
     * 发布指定版本。
     * 已经是唯一已发布版本时不再调用。
     * 其它已发布版本先撤回。目标尚未发布时，最后再发布目标。
     */
    static List<Step> publish(long targetId, List<Row> rows) {
        List<Step> steps = new ArrayList<>();
        boolean targetPublished = false;
        for (Row row : rows) {
            if (row.id() == targetId) {
                targetPublished = STATUS_PUBLISHED.equals(normalize(row.publishStatus()));
                continue;
            }
            if (STATUS_PUBLISHED.equals(normalize(row.publishStatus()))) {
                steps.add(new Step(row.id(), UNPUBLISH));
            }
        }
        if (targetPublished) {
            return steps;
        }
        steps.add(new Step(targetId, PUBLISH));
        return steps;
    }

    /** 撤回：只对当前已发布的版本调用撤回。 */
    static List<Step> unpublish(List<Row> rows) {
        List<Step> steps = new ArrayList<>();
        for (Row row : rows) {
            if (STATUS_PUBLISHED.equals(normalize(row.publishStatus()))) {
                steps.add(new Step(row.id(), UNPUBLISH));
            }
        }
        return steps;
    }

    private static String normalize(String status) {
        return status == null ? "" : status.trim();
    }
}
