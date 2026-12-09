package cn.cheers.x.emergency.command.service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

/**
 * 物资调拨怎么认原记录、怎么确认出库。
 *
 * <p>管什么：救援标明、出库占用、清单里每一件对应哪条设备或站内应急资源。确认前检查数量。
 * <p>不管什么：不读数据库，不写记录。
 * <p>禁止：没有对应到原记录时假装能出库。数量超过现存时仍放行。
 */
public final class MaterialDispatchRules {

    public static final String SOURCE_EQUIPMENT = "equipment";
    public static final String SOURCE_RESOURCE = "emergency_resource";

    private MaterialDispatchRules() {
    }

    /** 设备上的救援标明。只有明确写成真才算标明。空着不当成已标明。 */
    public static boolean rescueMarked(Object raw) {
        if (raw instanceof Boolean marked) {
            return marked;
        }
        if (raw instanceof Number number) {
            return number.intValue() == 1;
        }
        if (raw instanceof String text) {
            String value = text.trim();
            return "true".equalsIgnoreCase(value) || "是".equals(value) || "1".equals(value);
        }
        return false;
    }

    /** 这台设备已经出过库。空着表示还在存放点。 */
    public static boolean alreadyOutbound(Object raw) {
        return raw != null && !String.valueOf(raw).isBlank();
    }

    /**
     * 确认前检查未出库的行。数量不对就拒绝，调用方还没改任何记录。
     * 设备必须是 1 台。站内应急资源不能超过当时的可用数量。
     */
    public static void assertConfirmable(JSONArray plan, StockLook look) {
        if (plan == null) {
            return;
        }
        for (int i = 0; i < plan.size(); i++) {
            JSONObject order = plan.getJSONObject(i);
            if (order == null || order.getBooleanValue("confirmed")) {
                continue;
            }
            JSONArray lines = order.getJSONArray("lines");
            if (lines == null) {
                continue;
            }
            for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
                JSONObject line = lines.getJSONObject(lineIndex);
                if (line == null || line.getIntValue("quantity") <= 0) {
                    continue;
                }
                JSONArray units = line.getJSONArray("units");
                if (units == null || units.isEmpty()) {
                    throw new IllegalArgumentException(line.getString("materialName") + "没有对应到原来的设备或应急物资");
                }
                int covered = 0;
                for (int unitIndex = 0; unitIndex < units.size(); unitIndex++) {
                    JSONObject unit = units.getJSONObject(unitIndex);
                    if (unit == null) {
                        continue;
                    }
                    int quantity = unit.getIntValue("quantity");
                    if (quantity <= 0) {
                        throw new IllegalArgumentException("出库数量必须是正数");
                    }
                    covered += quantity;
                    long recordId = unit.getLongValue("recordId");
                    String source = unit.getString("source");
                    if (SOURCE_EQUIPMENT.equals(source)) {
                        if (quantity != 1) {
                            throw new IllegalArgumentException("一台设备一次只能出库一台");
                        }
                        if (!look.equipmentMarked(recordId)) {
                            throw new IllegalArgumentException("这台设备没有标明为救援物资");
                        }
                        if (look.equipmentOutbound(recordId)) {
                            throw new IllegalArgumentException("这台设备已经出库");
                        }
                        look.take(source, recordId, quantity);
                    } else if (SOURCE_RESOURCE.equals(source)) {
                        int available = look.resourceAvailable(recordId);
                        if (quantity > available) {
                            throw new IllegalArgumentException("超过这一处当时的可用数量");
                        }
                        look.take(source, recordId, quantity);
                    } else {
                        throw new IllegalArgumentException("看不出这一件来自设备还是应急物资");
                    }
                }
                if (covered != line.getIntValue("quantity")) {
                    throw new IllegalArgumentException(line.getString("materialName") + "的数量和对应记录不一致");
                }
            }
        }
    }

    /** 已出库的存放点，行不能被后来的保存改掉。 */
    public static void assertConfirmedUnchanged(JSONArray stored, JSONArray incoming) {
        if (stored == null) {
            return;
        }
        for (int i = 0; i < stored.size(); i++) {
            JSONObject previous = stored.getJSONObject(i);
            if (previous == null || !previous.getBooleanValue("confirmed")) {
                continue;
            }
            long pointId = previous.getLongValue("pointId");
            JSONObject next = findOrder(incoming, pointId);
            if (next == null || !sameLines(previous.getJSONArray("lines"), next.getJSONArray("lines"))) {
                throw new IllegalArgumentException("这一处已经出库，不能改数量");
            }
        }
    }

    private static JSONObject findOrder(JSONArray plan, long pointId) {
        if (plan == null) {
            return null;
        }
        for (int i = 0; i < plan.size(); i++) {
            JSONObject order = plan.getJSONObject(i);
            if (order != null && order.getLongValue("pointId") == pointId) {
                return order;
            }
        }
        return null;
    }

    private static boolean sameLines(JSONArray left, JSONArray right) {
        String leftKey = lineKey(left);
        String rightKey = lineKey(right);
        return leftKey.equals(rightKey);
    }

    private static String lineKey(JSONArray lines) {
        if (lines == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            JSONObject line = lines.getJSONObject(i);
            if (line == null) {
                continue;
            }
            builder.append(line.getString("materialCode"))
                    .append('=')
                    .append(line.getIntValue("quantity"))
                    .append(';');
        }
        return builder.toString();
    }

    /** 确认时要读的现存。由服务按原记录提供。 */
    public interface StockLook {
        boolean equipmentMarked(long recordId);

        boolean equipmentOutbound(long recordId);

        int resourceAvailable(long recordId);

        /** 这一件已经算进出库。后面的行要看到扣过之后的存量。 */
        void take(String source, long recordId, int quantity);
    }
}
