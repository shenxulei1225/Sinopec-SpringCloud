package cn.cheers.x.emergency.command.service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaterialDispatchRulesTest {

    @Test
    void onlyExplicitMarkCountsAsRescue() {
        assertTrue(MaterialDispatchRules.rescueMarked(true));
        assertTrue(MaterialDispatchRules.rescueMarked("是"));
        assertFalse(MaterialDispatchRules.rescueMarked(null));
        assertFalse(MaterialDispatchRules.rescueMarked(""));
    }

    @Test
    void resourceQuantityCannotExceedWhatIsLeft() {
        JSONArray plan = new JSONArray();
        plan.add(order(false, unit("emergency_resource", 7, 4), unit("emergency_resource", 7, 3)));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> MaterialDispatchRules.assertConfirmable(plan, new MemoryLook(Map.of(7, 5), Map.of())));
        assertEquals("超过这一处当时的可用数量", error.getMessage());
    }

    @Test
    void equipmentMustBeOneMarkedUnit() {
        JSONArray plan = new JSONArray();
        plan.add(order(false, unit("equipment", 3, 1)));
        MemoryLook look = new MemoryLook(Map.of(), Map.of(3L, true));
        MaterialDispatchRules.assertConfirmable(plan, look);
        assertTrue(look.takenEquipment.contains(3L));
    }

    @Test
    void confirmedPointCannotChangeQuantity() {
        JSONArray stored = new JSONArray();
        stored.add(order(true, unit("equipment", 3, 1)));
        JSONArray incoming = new JSONArray();
        JSONObject changed = order(true, unit("equipment", 3, 1));
        changed.getJSONArray("lines").getJSONObject(0).put("quantity", 2);
        incoming.add(changed);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> MaterialDispatchRules.assertConfirmedUnchanged(stored, incoming));
        assertEquals("这一处已经出库，不能改数量", error.getMessage());
    }

    private static JSONObject order(boolean confirmed, JSONObject... units) {
        JSONObject line = new JSONObject();
        line.put("materialCode", "吊车");
        line.put("materialName", "吊车");
        int quantity = 0;
        JSONArray unitList = new JSONArray();
        for (JSONObject unit : units) {
            quantity += unit.getIntValue("quantity");
            unitList.add(unit);
        }
        line.put("quantity", quantity);
        line.put("units", unitList);
        JSONArray lines = new JSONArray();
        lines.add(line);
        JSONObject order = new JSONObject();
        order.put("pointId", 1);
        order.put("confirmed", confirmed);
        order.put("lines", lines);
        return order;
    }

    private static JSONObject unit(String source, long recordId, int quantity) {
        JSONObject unit = new JSONObject();
        unit.put("source", source);
        unit.put("recordId", recordId);
        unit.put("quantity", quantity);
        return unit;
    }

    private static final class MemoryLook implements MaterialDispatchRules.StockLook {
        private final Map<Long, Integer> available;
        private final Map<Long, Boolean> marked;
        private final java.util.Set<Long> takenEquipment = new java.util.HashSet<>();

        private MemoryLook(Map<Integer, Integer> available, Map<Long, Boolean> marked) {
            this.available = new HashMap<>();
            available.forEach((key, value) -> this.available.put(key.longValue(), value));
            this.marked = marked;
        }

        @Override
        public boolean equipmentMarked(long recordId) {
            return Boolean.TRUE.equals(marked.get(recordId));
        }

        @Override
        public boolean equipmentOutbound(long recordId) {
            return takenEquipment.contains(recordId);
        }

        @Override
        public int resourceAvailable(long recordId) {
            return available.getOrDefault(recordId, 0);
        }

        @Override
        public void take(String source, long recordId, int quantity) {
            if (MaterialDispatchRules.SOURCE_RESOURCE.equals(source)) {
                available.put(recordId, resourceAvailable(recordId) - quantity);
                return;
            }
            takenEquipment.add(recordId);
        }
    }
}
