package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * append_list_item 在列表字段末尾追加一项；copy_input_value 把本次输入原样写进字段。
 */
class GenericValueEffectsTest {

    @Test
    void appendListItem_keepsExistingAndAddsKindTextAndRawInputs() {
        Map<String, Object> form = Map.of("count", 3);
        OperationContext context = new OperationContext(
                "emergency", "submit_report", 1L, 2L, false,
                Map.of("planId", "9", "level", "", "formData", form),
                Map.of("event_timeline", List.of(Map.of("kind", "intake"))));
        new AppendListItemEffect().apply(context, new OperationRuleParams(Map.of(
                "rule", "append_list_item",
                "field", "event_timeline",
                "kind", "submit_report",
                "fields", List.of("planId", "level"),
                "rawFields", List.of("formData"))));

        JSONArray rows = (JSONArray) context.staged().get("event_timeline");
        assertEquals(2, rows.size());
        assertEquals("intake", rows.getJSONObject(0).getString("kind"));
        JSONObject row = rows.getJSONObject(1);
        assertEquals("submit_report", row.getString("kind"));
        assertEquals("9", row.getString("planId"));
        assertFalse(row.containsKey("level"));
        assertEquals(3, row.getJSONObject("formData").getIntValue("count"));
        assertTrue(row.getString("recordId").length() > 0);
        assertTrue(row.getString("at").length() > 0);
    }

    @Test
    void appendListItem_rejectsNonListValue() {
        OperationContext context = new OperationContext(
                "emergency", "close_case", 1L, 2L, false, Map.of(), Map.of("event_timeline", "旧的文字"));
        assertThrows(RuntimeException.class, () -> new AppendListItemEffect().apply(context,
                new OperationRuleParams(Map.of("rule", "append_list_item", "field", "event_timeline", "kind", "x"))));
    }

    @Test
    void copyInputValue_stagesStructureAsIs() {
        List<Map<String, Object>> org = List.of(Map.of("group", "现场组"));
        OperationContext context = new OperationContext(
                "emergency", "start_response", 1L, 2L, false, Map.of("commandOrg", org), Map.of());
        new CopyInputValueEffect().apply(context, new OperationRuleParams(Map.of(
                "rule", "copy_input_value", "field", "command_org", "input", "commandOrg", "required", true)));
        assertSame(org, context.staged().get("command_org"));
    }

    @Test
    void copyInputValue_skipsOrRejectsMissingInput() {
        OperationContext context = new OperationContext(
                "emergency", "start_response", 1L, 2L, false, Map.of("level", ""), Map.of());
        new CopyInputValueEffect().apply(context, new OperationRuleParams(Map.of(
                "rule", "copy_input_value", "field", "response_level", "input", "level")));
        assertFalse(context.staged().containsKey("response_level"));
        assertThrows(RuntimeException.class, () -> new CopyInputValueEffect().apply(context,
                new OperationRuleParams(Map.of(
                        "rule", "copy_input_value", "field", "command_org", "input", "commandOrg", "required", true))));
    }
}
