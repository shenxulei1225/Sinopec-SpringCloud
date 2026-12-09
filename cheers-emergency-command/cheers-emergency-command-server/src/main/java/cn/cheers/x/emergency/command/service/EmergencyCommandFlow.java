package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.exception.ServiceException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.util.StringUtils;

/**
 * 预案上的应急流程图，只负责认出框和事项。
 *
 * 管什么：从预案读出图，确认要停住的框在这张图上，事项必须是这个框上已经写好的一条。
 * 不管什么：不写事件，不改阶段。写入由记下流程位置这个业务操作完成。
 * 禁止：图上没有的框或事项，用别的文字顶上。
 */
public final class EmergencyCommandFlow {

    private EmergencyCommandFlow() {
    }

    /** 预案上的图。还没画时为空。不是一张图时直接报错。 */
    public static JSONObject graph(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof String text) {
            if (!StringUtils.hasText(text)) {
                return null;
            }
            return JSONObject.parseObject(text);
        }
        if (raw instanceof JSONObject json) {
            return json;
        }
        return JSONObject.parseObject(JSON.toJSONString(raw));
    }

    /**
     * 记到事件脉络上的那一句。
     * 和框上的字相同，就记框上的字。否则必须是这个框的事项里的一条。
     */
    public static String timelineText(Object raw, String nodeId, String requested) {
        JSONObject graph = graph(raw);
        if (graph == null) {
            throw new ServiceException(400, "这份预案还没有应急流程图");
        }
        JSONObject node = findNode(graph, nodeId);
        String label = text(node.get("label"));
        if (!StringUtils.hasText(label)) {
            throw new ServiceException(400, "这个框还没有名称");
        }
        String asked = text(requested);
        if (!StringUtils.hasText(asked) || asked.equals(label)) {
            return label;
        }
        JSONArray items = node.getJSONArray("items");
        if (items != null) {
            for (Object item : items) {
                if (asked.equals(text(item))) {
                    return asked;
                }
            }
        }
        throw new ServiceException(400, "流程图上没有这一项");
    }

    private static JSONObject findNode(JSONObject graph, String nodeId) {
        JSONArray nodes = graph.getJSONArray("nodes");
        if (nodes == null) {
            throw new ServiceException(400, "流程图上没有这个框");
        }
        for (int index = 0; index < nodes.size(); index += 1) {
            JSONObject node = nodes.getJSONObject(index);
            if (node != null && text(nodeId).equals(text(node.get("id")))) {
                return node;
            }
        }
        throw new ServiceException(400, "流程图上没有这个框");
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
