package cn.cheers.x.emergency.command.service;

/**
 * 接报和指挥页上怎么说出所属单位。
 *
 * 管什么：管线段、场站两边读出的单位，收成给用户看的一句。
 * 不管什么：不从组织树上查找。查找在 OwningUnitResolver。
 * 禁止：两边不一致时替用户选一边。
 */
final class OwningUnitTexts {

    private OwningUnitTexts() {
    }

    static String explain(String segmentUnit, String segmentGap, String facilityUnit, String facilityGap) {
        String segment = sentence("管线段", segmentUnit, segmentGap);
        String facility = sentence("场站", facilityUnit, facilityGap);
        if (!segment.isEmpty() && !facility.isEmpty()) {
            if (segmentUnit != null && segmentUnit.equals(facilityUnit)) {
                return "所属单位是" + segmentUnit + "。";
            }
            return segment + facility;
        }
        if (!segment.isEmpty()) {
            return onlyOne(segmentUnit, segment);
        }
        if (!facility.isEmpty()) {
            return onlyOne(facilityUnit, facility);
        }
        return "";
    }

    private static String onlyOne(String unit, String sentence) {
        return unit == null || unit.isEmpty() ? sentence : "所属单位是" + unit + "。";
    }

    private static String sentence(String side, String unit, String gap) {
        if (unit != null && !unit.isEmpty()) {
            return side + "的所属单位是" + unit + "。";
        }
        return gap == null ? "" : gap;
    }
}
