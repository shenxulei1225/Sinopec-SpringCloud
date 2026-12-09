package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationEffect;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * 效果「在列表字段末尾追加一项」（append_list_item）。
 *
 * 用户点一次业务操作，记录上的某个列表字段（例如事件脉络）末尾多一项。已有的项原样保留。
 * 新的一项固定带：recordId（随机编号）、kind（参数里写的种类）、at（这一刻，精确到秒）。
 *
 * 参数：
 * - field：要追加的列表字段编码，字段值是 JSON 数组
 * - kind：这一项的种类
 * - fields：从本次输入抄成文字的项；输入里空着的不写
 * - rawFields：从本次输入原样抄的项（例如上报的表单内容）；输入里没有的不写
 *
 * 不管什么：哪一项该不该追加（由条件管）；读页面时怎么展示。
 * 禁止：改写或删掉已有的项；字段值不是数组时当成空数组覆盖掉。
 */
@Component
public class AppendListItemEffect implements OperationEffect {

    @Override
    public String code() {
        return "append_list_item";
    }

    @Override
    public void apply(OperationContext context, OperationRuleParams params) {
        String field = params.text("field");
        JSONArray next = readArray(context.fieldValue(field), params, field);
        JSONObject item = new JSONObject();
        item.put("recordId", UUID.randomUUID().toString());
        item.put("kind", params.text("kind"));
        item.put("at", LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
        for (String key : params.textList("fields")) {
            String value = OperationContext.textOf(context.inputValue(key));
            if (!value.isEmpty()) {
                item.put(key, value);
            }
        }
        for (String key : params.textList("rawFields")) {
            Object value = context.inputValue(key);
            if (value != null) {
                item.put(key, value);
            }
        }
        next.add(item);
        context.stage(field, next);
    }

    /** 记录上这一栏的现有列表。没有值时从空列表开始；有值但不是数组时拒绝，免得把原内容冲掉。 */
    private static JSONArray readArray(Object raw, OperationRuleParams params, String field) {
        if (raw == null) {
            return new JSONArray();
        }
        if (raw instanceof String text) {
            String trimmed = text.trim();
            if (trimmed.isEmpty()) {
                return new JSONArray();
            }
            if (!trimmed.startsWith("[")) {
                throw params.configError("字段 " + field + " 的值不是列表");
            }
            return JSON.parseArray(trimmed);
        }
        Object parsed = JSON.parse(JSON.toJSONString(raw));
        if (!(parsed instanceof JSONArray array)) {
            throw params.configError("字段 " + field + " 的值不是列表");
        }
        return array;
    }
}
