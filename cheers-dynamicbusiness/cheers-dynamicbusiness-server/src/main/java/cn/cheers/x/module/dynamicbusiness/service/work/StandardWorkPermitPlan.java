package cn.cheers.x.module.dynamicbusiness.service.work;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 把标准作业上引用的许可证类型收成一份方案要办的类型。
 *
 * 管什么：按引用到的类型编号去重，空引用表示不办许可。
 * 不管什么：不读种类文字，不写方案，不建许可。
 */
public final class StandardWorkPermitPlan {

    /** 焊接、焊缝检测现场记录必须挂「要求的证书范围」是动火的那张已批准许可。 */
    public static final String HOT_WORK_RANGE = "动火";

    private StandardWorkPermitPlan() {
    }

    /** 多条标准作业引用的类型编号收成一份。先出现的排在前面，重复的只留一次。 */
    public static List<Long> unionIds(List<List<Long>> groups) {
        Set<Long> found = new LinkedHashSet<>();
        if (groups != null) {
            for (List<Long> group : groups) {
                if (group != null) {
                    found.addAll(group);
                }
            }
        }
        return List.copyOf(found);
    }

    /**
     * 从引用字段里取出类型编号。
     * 空、空数组表示不办。接受编号、{id}、{entityTypeCode,id}。
     */
    public static List<Long> parseIds(Object raw) {
        if (raw == null) {
            return List.of();
        }
        if (raw instanceof Map<?, ?> map) {
            Long id = oneId(map.get("id"));
            return id == null ? List.of() : List.of(id);
        }
        if (raw instanceof List<?> list) {
            List<Long> ids = new ArrayList<>();
            for (Object item : list) {
                Long id = item instanceof Map<?, ?> map ? oneId(map.get("id")) : oneId(item);
                if (id != null && !ids.contains(id)) {
                    ids.add(id);
                }
            }
            return List.copyOf(ids);
        }
        Long id = oneId(raw);
        return id == null ? List.of() : List.of(id);
    }

    /** 现场记录要核对的证书范围。焊接和焊缝检测是动火，其它种类返回空。 */
    public static String certificateRangeForRecord(String recordKind) {
        if ("焊接".equals(recordKind) || "焊缝检测".equals(recordKind)) {
            return HOT_WORK_RANGE;
        }
        return "";
    }

    private static Long oneId(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number number) {
            return number.longValue();
        }
        String text = String.valueOf(raw).trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
