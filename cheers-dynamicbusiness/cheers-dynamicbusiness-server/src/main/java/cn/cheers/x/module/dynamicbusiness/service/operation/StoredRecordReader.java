package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityDedicatedColumnService;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.ResultSetMetaData;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 默认「修改」保存前，读出这条记录原来存的值。
 *
 * 管什么：给默认操作的条件和状态字段锁定提供原值。
 * 专用列用列上的值。状态写在 custom_fields 里时，把这一层的键摊进原值，不盖掉同名专用列。
 * 不管什么：关联、展示名，也不拆开嵌套对象。展示和详情仍走实体查询。
 * 禁止：读不到时编一行。没有专用表的目录返回空表，表示没有原值可比。
 */
@Component
public class StoredRecordReader {

    private static final Pattern TABLE_NAME = Pattern.compile("^ent_[a-z0-9_]+$");

    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private EntityTableNameHandler entityTableNameHandler;

    public Map<String, Object> read(String entityTypeCode, Long entityId) {
        if (entityId == null || !entityTableNameHandler.isDynamicTable(entityTypeCode)) {
            return Map.of();
        }
        String table = entityTableNameHandler.resolvePhysicalTableName(entityTypeCode);
        if (!TABLE_NAME.matcher(table).matches()) {
            throw new IllegalStateException("专用表名不合规：" + table);
        }
        Map<String, Object> stored = jdbcTemplate.query(
                "SELECT * FROM dynamicbusiness." + table + " WHERE id = ? AND deleted = false",
                rs -> {
                    if (!rs.next()) {
                        return Map.<String, Object>of();
                    }
                    ResultSetMetaData meta = rs.getMetaData();
                    Map<String, Object> values = new LinkedHashMap<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        values.put(meta.getColumnLabel(i), rs.getObject(i));
                    }
                    return values;
                },
                entityId);
        if (stored == null || stored.isEmpty()) {
            return Map.of();
        }
        overlayCustomFields(stored);
        return stored;
    }

    /**
     * 状态字段可能没有专用列，只在 custom_fields 里。
     * 核对「这次有没有改状态」时必须看得到原值，否则原样保存也会被当成改了状态。
     * 同名专用列保持列上的值。袋子不是对象时不摊。
     */
    static void overlayCustomFields(Map<String, Object> row) {
        Object parsed = EntityDedicatedColumnService.normalizePhysicalDbValue(row.get("custom_fields"));
        if (!(parsed instanceof Map<?, ?> bag)) {
            return;
        }
        for (Map.Entry<?, ?> entry : bag.entrySet()) {
            if (!(entry.getKey() instanceof String key) || key.isBlank() || row.containsKey(key)) {
                continue;
            }
            row.put(key, entry.getValue());
        }
    }
}
