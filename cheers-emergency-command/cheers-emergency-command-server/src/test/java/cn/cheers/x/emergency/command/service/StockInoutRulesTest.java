package cn.cheers.x.emergency.command.service;

import com.alibaba.fastjson2.JSONArray;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockInoutRulesTest {

    @Test
    void stepWithoutModuleIsNotHung() {
        JSONArray modules = JSONArray.parseArray("""
                [{"nodeKey":"a","moduleCode":"stock_inout"}]
                """);
        assertTrue(StockInoutRules.stepHasModule(modules, "a"));
        assertFalse(StockInoutRules.stepHasModule(modules, "b"));
    }

    @Test
    void issueKeepsQuantityAndRejectsWhenMoreThanAvailable() {
        JSONArray slips = StockInoutRules.issue(null, "I", "step-1", "9",
                new BigDecimal("5"), new BigDecimal("2"), "TAG-1");
        assertEquals(StockInoutRules.STATUS_PENDING, slips.getJSONObject(0).getString("status"));
        assertThrows(IllegalArgumentException.class, () -> StockInoutRules.issue(
                slips, "I", "step-1", "9", new BigDecimal("5"), new BigDecimal("6"), "TAG-2"));
    }

    @Test
    void confirmRejectsWrongTagAndDeductsWhenTagMatches() {
        JSONArray slips = StockInoutRules.issue(null, "I", "step-1", "9",
                new BigDecimal("5"), new BigDecimal("2"), "TAG-1");
        String recordId = slips.getJSONObject(0).getString("recordId");
        assertThrows(IllegalArgumentException.class, () -> StockInoutRules.confirm(
                slips, "I", "step-1", recordId, "OTHER", new BigDecimal("5"), new BigDecimal("1")));
        assertEquals(StockInoutRules.STATUS_PENDING, slips.getJSONObject(0).getString("status"));
        StockInoutRules.Confirm confirmed = StockInoutRules.confirm(
                slips, "I", "step-1", recordId, "TAG-1", new BigDecimal("5"), new BigDecimal("4"));
        assertEquals(new BigDecimal("3"), confirmed.available());
        assertTrue(confirmed.belowSafetyStock());
        assertEquals(StockInoutRules.STATUS_CONFIRMED, confirmed.slips().getJSONObject(0).getString("status"));
    }
}
