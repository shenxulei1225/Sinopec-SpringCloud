package cn.cheers.x.emergency.command.service;

import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 从动态数据管理返回的记录上取字段值。
 *
 * <p>管什么：型号字段和专用列分在两袋里，这里先查型号字段，再查基础字段。名称、型号、上级只在基础字段里。
 * <p>不管什么：不给缺的字段编默认值。没有就是 null，由调用方决定报错还是空着。
 */
final class RecordFields {

    private RecordFields() {
    }

    static Object field(EntityRespDTO record, String code) {
        if (record.getCustomFields() != null && record.getCustomFields().get(code) != null) {
            return record.getCustomFields().get(code);
        }
        if (record.getBaseFields() != null) {
            return record.getBaseFields().get(code);
        }
        return null;
    }

    static String name(EntityRespDTO record) {
        Object raw = record.getBaseFields() == null ? null : record.getBaseFields().get("name");
        return raw == null ? null : String.valueOf(raw);
    }

    static Long modelId(EntityRespDTO record) {
        return asLong(record.getBaseFields() == null ? null : record.getBaseFields().get("modelId"));
    }

    static Long parentId(EntityRespDTO record) {
        return asLong(record.getBaseFields() == null ? null : record.getBaseFields().get("parentId"));
    }

    /** 记录上现有的型号字段，拷一份再改，不动原记录。 */
    static Map<String, Object> copyCustom(EntityRespDTO record) {
        return record.getCustomFields() == null
                ? new LinkedHashMap<>() : new LinkedHashMap<>(record.getCustomFields());
    }

    private static Long asLong(Object raw) {
        if (raw instanceof Number number) {
            return number.longValue();
        }
        if (raw instanceof String text && !text.isBlank()) {
            try {
                return Long.valueOf(text.trim());
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }
}
