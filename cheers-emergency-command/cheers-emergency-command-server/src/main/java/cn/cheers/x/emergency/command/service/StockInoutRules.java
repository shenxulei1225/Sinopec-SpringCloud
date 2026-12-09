package cn.cheers.x.emergency.command.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * 出入库挂在响应步骤上，单据写在这一次事件上。
 *
 * <p>管什么：判断这一步有没有挂出入库；出库写成待装车；装车确认核对标签，通过后才扣可用数量。
 * <p>不管什么：不改预案步骤说明。集团步骤正文和本地挂载不是同一栏。
 * <p>禁止：标签不一致时改数量或改单据状态。出库数量大于现存数量时写出库单。
 */
public final class StockInoutRules {

    /** 本地挂在响应步骤上的模块编号。 */
    public static final String MODULE = "stock_inout";
    /** 预案上的本地挂载。集团更新步骤正文时不写这一栏。 */
    public static final String LOCAL_MODULES = "local_step_modules";
    /** 这一次事件上的出入库单。 */
    public static final String SLIPS = "stock_inout_slips";
    public static final String STATUS_PENDING = "待装车";
    public static final String STATUS_CONFIRMED = "已装车确认";

    private StockInoutRules() {
    }

    /** 挂了这个模块的步骤编号。挂载不是数组时是空列表。 */
    public static java.util.List<String> nodeKeys(Object raw, String moduleCode) {
        java.util.List<String> keys = new java.util.ArrayList<>();
        JSONArray modules = asArray(raw);
        for (int i = 0; i < modules.size(); i++) {
            JSONObject row = modules.getJSONObject(i);
            if (row == null || !moduleCode.equals(text(row.get("moduleCode")))) {
                continue;
            }
            String nodeKey = text(row.get("nodeKey"));
            if (!nodeKey.isEmpty() && !keys.contains(nodeKey)) {
                keys.add(nodeKey);
            }
        }
        return keys;
    }

    /** 这一步已经挂了出入库。挂载不是数组时当作没挂。 */
    public static boolean stepHasModule(Object raw, String nodeKey) {
        JSONArray modules = asArray(raw);
        for (int i = 0; i < modules.size(); i++) {
            JSONObject row = modules.getJSONObject(i);
            if (row == null) {
                continue;
            }
            if (nodeKey.equals(text(row.get("nodeKey"))) && MODULE.equals(text(row.get("moduleCode")))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 写出库单，状态为待装车。此时不改数量。
     * 数量不是正数、或大于现存数量时拒绝，不新增单据。
     */
    public static JSONArray issue(Object slipsRaw, String level, String nodeKey,
                                  String resourceId, BigDecimal available, BigDecimal quantity, String tagCode) {
        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException("出库数量要大于 0");
        }
        if (available == null) {
            throw new IllegalArgumentException("这件资源没有可用数量");
        }
        if (quantity.compareTo(available) > 0) {
            throw new IllegalArgumentException("出库数量大于现存数量");
        }
        if (tagCode == null || tagCode.isBlank()) {
            throw new IllegalArgumentException("请填写标签");
        }
        JSONArray slips = asArray(slipsRaw);
        JSONObject slip = new JSONObject();
        slip.put("recordId", UUID.randomUUID().toString());
        slip.put("level", level);
        slip.put("nodeKey", nodeKey);
        slip.put("resourceId", resourceId);
        slip.put("quantity", quantity.toPlainString());
        slip.put("tagCode", tagCode.trim());
        slip.put("status", STATUS_PENDING);
        slip.put("issuedAt", LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
        slips.add(slip);
        return slips;
    }

    /**
     * 装车确认。扫到的标签和这一张单上的标签一致，才改为已装车确认，并返回扣减后的可用数量。
     * 不一致时抛错，调用方不得写数量，也不得改单据。
     */
    public static Confirm confirm(Object slipsRaw, String level, String nodeKey, String recordId,
                                  String scannedTag, BigDecimal available, BigDecimal safetyStock) {
        JSONArray slips = asArray(slipsRaw);
        JSONObject target = null;
        for (int i = 0; i < slips.size(); i++) {
            JSONObject row = slips.getJSONObject(i);
            if (row == null) {
                continue;
            }
            if (recordId.equals(text(row.get("recordId")))
                    && level.equals(text(row.get("level")))
                    && nodeKey.equals(text(row.get("nodeKey")))) {
                target = row;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("没有这张出库单");
        }
        if (!STATUS_PENDING.equals(text(target.get("status")))) {
            throw new IllegalArgumentException("这张单已经装车确认");
        }
        String expected = text(target.get("tagCode"));
        if (expected.isEmpty() || scannedTag == null || !expected.equals(scannedTag.trim())) {
            throw new IllegalArgumentException("标签和出库明细不一致");
        }
        BigDecimal quantity = new BigDecimal(text(target.get("quantity")));
        if (available == null) {
            throw new IllegalArgumentException("这件资源没有可用数量");
        }
        if (quantity.compareTo(available) > 0) {
            throw new IllegalArgumentException("出库数量大于现存数量");
        }
        BigDecimal nextAvailable = available.subtract(quantity);
        target.put("status", STATUS_CONFIRMED);
        target.put("confirmedAt", LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
        boolean belowSafety = safetyStock != null && nextAvailable.compareTo(safetyStock) < 0;
        return new Confirm(slips, nextAvailable, belowSafety);
    }

    public static JSONArray asArray(Object raw) {
        if (raw == null) {
            return new JSONArray();
        }
        if (raw instanceof JSONArray array) {
            return JSON.parseArray(array.toJSONString());
        }
        if (raw instanceof String text) {
            String trimmed = text.trim();
            if (trimmed.isEmpty()) {
                return new JSONArray();
            }
            if (!trimmed.startsWith("[")) {
                throw new IllegalArgumentException("出入库记录不是列表");
            }
            return JSON.parseArray(trimmed);
        }
        Object parsed = JSON.parse(JSON.toJSONString(raw));
        if (!(parsed instanceof JSONArray array)) {
            throw new IllegalArgumentException("出入库记录不是列表");
        }
        return array;
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    /** 装车确认通过后的单据和可用数量。 */
    public record Confirm(JSONArray slips, BigDecimal available, boolean belowSafetyStock) {
    }
}
