package cn.cheers.x.module.dynamicbusiness.service.datapermission;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.datapermission.DutyPostUserDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.datapermission.DutyPostUserMapper;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 读取职务上的人员。
 * 管什么：一个职务上的人；一家公司上若干职务名称对应的人。
 * 不管什么：写入。任职。数据范围。
 * 公司范围含挂在这家公司上的职务，以及挂在这家公司部门上的职务。
 */
@Service
public class DutyPostUserQueryService {

    /** 一家公司上，某个职务对应的一个人员编号。同一职务可以有多条。dutyCode 是职务编号，按名称查时为空。 */
    public record CompanyDutyHolder(String dutyName, Long userId, String dutyCode) {
        public CompanyDutyHolder(String dutyName, Long userId) {
            this(dutyName, userId, "");
        }
    }

    public record DutyPostUserView(DutyPostUserDO row, String userName) {
    }

    /** 挂在部门上的一条职务。departmentId 是部门目录编号。 */
    public record DepartmentDutyPost(Long dutyPostId, String name, Long departmentId) {
    }

    /** 一条职务上的一个人。同一职务可以有多条，按任命先后。 */
    public record PostHolder(Long dutyPostId, Long userId, String userName) {
    }

    @Resource
    private DutyPostUserMapper dutyPostUserMapper;
    @Resource
    private DataScopeConditionResolver conditionResolver;
    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private EntityTableNameHandler entityTableNameHandler;

    /** 这个职务上的全部人员。姓名来自用户目录。 */
    public List<DutyPostUserView> listByDutyPostId(Long dutyPostId) {
        if (dutyPostId == null) {
            return List.of();
        }
        List<DutyPostUserDO> rows = dutyPostUserMapper.selectListByDutyPostId(dutyPostId);
        if (rows.isEmpty()) {
            return List.of();
        }
        List<Map.Entry<String, Long>> refs = new ArrayList<>();
        rows.forEach(row -> refs.add(Map.entry("user_account", row.getUserId())));
        Map<Long, String> names = conditionResolver.selectNamesByCatalog(refs).getOrDefault("user_account", Map.of());
        return rows.stream().map(row -> new DutyPostUserView(row, names.get(row.getUserId()))).toList();
    }

    /**
     * 这家公司上，这些职务名称各有哪些人。
     * 挂在公司上的职务，和挂在该公司部门上的职务，都算。
     * 同一职务有多人时全部返回，不挑一个。按分配先后排，先分配的在前。
     */
    public List<CompanyDutyHolder> listOnCompany(Long organizationId, List<String> dutyNames) {
        Set<String> names = new LinkedHashSet<>();
        if (dutyNames != null) {
            for (String name : dutyNames) {
                if (StringUtils.hasText(name)) {
                    names.add(name.trim());
                }
            }
        }
        if (organizationId == null || names.isEmpty()) {
            return List.of();
        }
        String dutyTable = physicalTable("duty_post");
        String departmentTable = physicalTable("department");
        String placeholders = String.join(", ", names.stream().map(name -> "?").toList());
        String sql = """
                SELECT d.name, u.user_id
                FROM %s d
                JOIN dynamic_duty_post_user u
                  ON u.duty_post_id = d.id AND u.deleted = false AND u.tenant_id = ?
                WHERE d.deleted = false
                  AND d.name IN (%s)
                  AND (
                    (d.custom_fields ->> 'managementUnitRegistry' = 'organization'
                     AND d.custom_fields ->> 'managementUnitId' = ?)
                    OR (d.custom_fields ->> 'managementUnitRegistry' = 'department'
                        AND d.custom_fields ->> 'managementUnitId' IN (
                          SELECT dept.id::text FROM %s dept
                          WHERE dept.deleted = false AND dept.organization_id = ?
                        ))
                  )
                ORDER BY u.id
                """.formatted(dutyTable, placeholders, departmentTable);
        List<Object> args = new ArrayList<>();
        args.add(TenantContextHolder.getRequiredTenantId());
        args.addAll(names);
        args.add(String.valueOf(organizationId));
        args.add(organizationId);
        return jdbcTemplate.query(sql, (rs, rowNum) -> new CompanyDutyHolder(rs.getString(1), rs.getLong(2)), args.toArray());
    }

    /**
     * 这家公司上，这些职务编号各有哪些人。
     * 编号是职务 code 的末段，例如 pipeline-principal。不按职务名称对文字。
     */
    public List<CompanyDutyHolder> listOnCompanyByDutyCode(Long organizationId, List<String> dutyCodes) {
        Set<String> codes = new LinkedHashSet<>();
        if (dutyCodes != null) {
            for (String code : dutyCodes) {
                if (code != null && code.matches("[a-z0-9]+(-[a-z0-9]+)*")) {
                    codes.add(code);
                }
            }
        }
        if (organizationId == null || codes.isEmpty()) {
            return List.of();
        }
        String dutyTable = physicalTable("duty_post");
        String departmentTable = physicalTable("department");
        String placeholders = String.join(" OR ", codes.stream().map(code -> "d.code LIKE ?").toList());
        String sql = """
                SELECT d.name, u.user_id, d.code
                FROM %s d
                JOIN dynamic_duty_post_user u
                  ON u.duty_post_id = d.id AND u.deleted = false AND u.tenant_id = ?
                WHERE d.deleted = false
                  AND (%s)
                  AND (
                    (d.custom_fields ->> 'managementUnitRegistry' = 'organization'
                     AND d.custom_fields ->> 'managementUnitId' = ?)
                    OR (d.custom_fields ->> 'managementUnitRegistry' = 'department'
                        AND d.custom_fields ->> 'managementUnitId' IN (
                          SELECT dept.id::text FROM %s dept
                          WHERE dept.deleted = false AND dept.organization_id = ?
                        ))
                  )
                ORDER BY u.id
                """.formatted(dutyTable, placeholders, departmentTable);
        List<Object> args = new ArrayList<>();
        args.add(TenantContextHolder.getRequiredTenantId());
        for (String code : codes) {
            args.add("%-" + code);
        }
        args.add(String.valueOf(organizationId));
        args.add(organizationId);
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            String stored = rs.getString(3);
            String matched = "";
            for (String code : codes) {
                if (stored != null && stored.endsWith("-" + code)) {
                    matched = code;
                    break;
                }
            }
            return new CompanyDutyHolder(rs.getString(1), rs.getLong(2), matched);
        }, args.toArray());
    }

    /**
     * 这些部门上已经建好的职务。
     * 只认挂在部门上的职务。部门编号为空时返回空列表。
     */
    public List<DepartmentDutyPost> listOnDepartments(Collection<Long> departmentIds) {
        List<String> ids = new ArrayList<>();
        if (departmentIds != null) {
            for (Long id : departmentIds) {
                if (id != null && id > 0) {
                    ids.add(String.valueOf(id));
                }
            }
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        String dutyTable = physicalTable("duty_post");
        String placeholders = String.join(", ", ids.stream().map(id -> "?").toList());
        String sql = """
                SELECT d.id, d.name, d.custom_fields ->> 'managementUnitId'
                FROM %s d
                WHERE d.deleted = false
                  AND d.custom_fields ->> 'managementUnitRegistry' = 'department'
                  AND d.custom_fields ->> 'managementUnitId' IN (%s)
                ORDER BY d.name, d.id
                """.formatted(dutyTable, placeholders);
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            String raw = rs.getString(3);
            long departmentId;
            try {
                departmentId = Long.parseLong(raw);
            } catch (NumberFormatException ex) {
                return null;
            }
            return new DepartmentDutyPost(rs.getLong(1), rs.getString(2), departmentId);
        }, ids.toArray()).stream().filter(row -> row != null && row.dutyPostId() != null).toList();
    }

    /**
     * 这些职务上已经任命的人。
     * 同一职务有几位就返回几位，按任命先后。没有任命的职务不出现。
     */
    public List<PostHolder> listHoldersOfPosts(Collection<Long> dutyPostIds) {
        List<Long> ids = new ArrayList<>();
        if (dutyPostIds != null) {
            for (Long id : dutyPostIds) {
                if (id != null && id > 0 && !ids.contains(id)) {
                    ids.add(id);
                }
            }
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        List<DutyPostUserDO> rows = dutyPostUserMapper.selectListByDutyPostIds(ids);
        if (rows.isEmpty()) {
            return List.of();
        }
        List<Map.Entry<String, Long>> refs = new ArrayList<>();
        rows.forEach(row -> refs.add(Map.entry("user_account", row.getUserId())));
        Map<Long, String> names = conditionResolver.selectNamesByCatalog(refs).getOrDefault("user_account", Map.of());
        List<PostHolder> holders = new ArrayList<>();
        for (DutyPostUserDO row : rows) {
            if (row.getDutyPostId() == null || row.getUserId() == null) {
                continue;
            }
            holders.add(new PostHolder(row.getDutyPostId(), row.getUserId(), names.get(row.getUserId())));
        }
        return holders;
    }

    private String physicalTable(String registryCode) {
        String table = entityTableNameHandler.resolvePhysicalTableName(registryCode);
        if (!StringUtils.hasText(table) || !table.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new ServiceException(400, "读不到职务所在的目录");
        }
        return table;
    }
}
