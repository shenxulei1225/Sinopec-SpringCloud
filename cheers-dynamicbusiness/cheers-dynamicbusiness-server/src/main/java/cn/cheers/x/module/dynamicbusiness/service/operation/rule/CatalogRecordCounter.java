package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 标准规则查数用：在一本目录的专用表里数符合条件的记录。
 *
 * 管什么：按配置里的目录编码找到专用表，按「列 = 值」数未删除的记录；可加「某日期列不早于今天」。
 * 不管什么：判断结果对用户意味着什么，那是各条标准规则的事。
 * 禁止：目录没有专用表时假装数到 0。列名、表名只认小写字母、数字和下划线，防止配置拼进 SQL。
 */
@Component
public class CatalogRecordCounter {

    private static final Pattern TABLE_NAME = Pattern.compile("^ent_[a-z0-9_]+$");
    private static final Pattern COLUMN_NAME = Pattern.compile("^[a-z][a-z0-9_]*$");

    private final EntityTableNameHandler entityTableNameHandler;
    private final JdbcTemplate jdbcTemplate;

    public CatalogRecordCounter(EntityTableNameHandler entityTableNameHandler, JdbcTemplate jdbcTemplate) {
        this.entityTableNameHandler = entityTableNameHandler;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 本租户这本目录里，各列都等于给定值的未删除记录数。值按文字比较，空值只和空值相等。
     *
     * @param excludeId       不算这一条（修改时排除自己）；新建传空
     * @param activeDateField 非空时只算这一列不早于今天的记录（例如有效期结束）
     */
    public int count(String catalog, Map<String, String> equals, Long excludeId, String activeDateField) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM dynamicbusiness.")
                .append(tableOf(catalog))
                .append(" WHERE tenant_id = ? AND deleted = false AND id <> ?");
        List<Object> args = new ArrayList<>();
        args.add(TenantContextHolder.getRequiredTenantId());
        args.add(excludeId == null ? 0L : excludeId);
        for (Map.Entry<String, String> condition : equals.entrySet()) {
            sql.append(" AND CAST(").append(column(condition.getKey()))
                    .append(" AS text) IS NOT DISTINCT FROM CAST(? AS text)");
            args.add(StringUtils.hasText(condition.getValue()) ? condition.getValue() : null);
        }
        if (StringUtils.hasText(activeDateField)) {
            String column = column(activeDateField);
            sql.append(" AND ").append(column).append(" IS NOT NULL AND ").append(column).append(" >= CURRENT_DATE");
        }
        Integer count = jdbcTemplate.queryForObject(sql.toString(), Integer.class, args.toArray());
        return count == null ? 0 : count;
    }

    /** 这本目录里有没有这条未删除的记录。 */
    public boolean exists(String catalog, long id) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dynamicbusiness." + tableOf(catalog) + " WHERE deleted = false AND id = ?",
                Integer.class, id);
        return count != null && count > 0;
    }

    private String tableOf(String catalog) {
        String table = entityTableNameHandler.resolvePhysicalTableName(catalog);
        if (!StringUtils.hasText(table) || !TABLE_NAME.matcher(table).matches()) {
            throw new ServiceException(400, "目录「" + catalog + "」还没有专用表，不能用于业务操作规则");
        }
        return table;
    }

    private static String column(String name) {
        if (!COLUMN_NAME.matcher(name).matches()) {
            throw new ServiceException(400, "业务操作规则里的字段编码不合规：" + name);
        }
        return name;
    }
}
