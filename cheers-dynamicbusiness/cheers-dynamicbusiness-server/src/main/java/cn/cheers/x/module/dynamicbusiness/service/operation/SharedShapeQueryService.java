package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 共用形状查询。
 *
 * <p>管什么：某本目录实现了哪些共用形状。</p>
 * <p>不管什么：形状定义的增删改、业务操作执行。</p>
 * <p>禁止：读路径补写成员关系。</p>
 */
@Service
public class SharedShapeQueryService {

    @Resource
    private JdbcTemplate jdbcTemplate;

    /** 这本目录实现的共用形状编码，没有就是空表。 */
    public List<String> listShapeCodesForCatalog(String entityTypeCode) {
        if (entityTypeCode == null || entityTypeCode.isBlank()) {
            return List.of();
        }
        return jdbcTemplate.queryForList(
                """
                        SELECT shape_code FROM dynamicbusiness.dynamic_shared_shape_member
                        WHERE deleted = FALSE AND tenant_id = ? AND entity_type_code = ?
                        ORDER BY shape_code
                        """,
                String.class,
                TenantContextHolder.getRequiredTenantId(),
                entityTypeCode.trim());
    }
}
