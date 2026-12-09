package cn.cheers.x.module.dynamicbusiness.service.work;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import cn.cheers.x.module.dynamicbusiness.service.operation.rule.CatalogRecordCounter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 核对一张许可上点名的人，是否持有未过期的对应证书。
 *
 * 管什么：按许可证类型上写的证书范围，核对人员资质。只认人员编号。
 * 不管什么：不把证书抄到许可上，不改许可状态。
 * 禁止：用焊工证代替动火许可。
 */
@Component
public class PermitHolderCheck {

    private final CatalogRecordCounter counter;
    private final JdbcTemplate jdbcTemplate;
    private final EntityTableNameHandler tableNameHandler;

    public PermitHolderCheck(CatalogRecordCounter counter, JdbcTemplate jdbcTemplate,
                             EntityTableNameHandler tableNameHandler) {
        this.counter = counter;
        this.jdbcTemplate = jdbcTemplate;
        this.tableNameHandler = tableNameHandler;
    }

    /** 读许可证类型上的「要求的证书范围」。类型不存在就报错。 */
    public String certificateRange(long typeId) {
        String table = tableNameHandler.resolvePhysicalTableName("permit_type");
        List<String> ranges = jdbcTemplate.query(
                "SELECT required_certificate_range FROM dynamicbusiness." + table
                        + " WHERE tenant_id = ? AND deleted = false AND id = ?",
                (rs, row) -> rs.getString("required_certificate_range"),
                TenantContextHolder.getRequiredTenantId(), typeId);
        if (ranges.isEmpty()) {
            throw new ServiceException(400, "所选许可证类型不存在");
        }
        return ranges.get(0) == null ? "" : ranges.get(0).trim();
    }

    /** 至少一名持证人，且每人都有一张未过期、准许作业等于该许可证类型所要求范围的证书。 */
    public void requireQualified(String certificateRange, Object holdersRaw) {
        if (certificateRange == null || certificateRange.isBlank()) {
            throw new ServiceException(400, "这个许可证类型没有写要求的证书范围");
        }
        List<Holder> holders = parse(holdersRaw);
        if (holders.isEmpty()) {
            throw new ServiceException(400, "请为该许可证点名具备" + certificateRange + "证书的人员");
        }
        for (Holder holder : holders) {
            if (counter.count("person_certificate", match(certificateRange, holder), null, "certificate_valid_until") == 0) {
                throw new ServiceException(400, "点名的人没有未过期的" + certificateRange + "证书");
            }
        }
    }

    private static Map<String, String> match(String certificateRange, Holder holder) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("holder_kind", holder.holderKind);
        values.put("certificate_work_range", certificateRange);
        if ("内部人员".equals(holder.holderKind)) {
            values.put("internal_user_id", String.valueOf(holder.personId));
            return values;
        }
        if ("外部施工人员".equals(holder.holderKind)) {
            values.put("external_worker_id", String.valueOf(holder.personId));
            return values;
        }
        throw new ServiceException(400, "持证人只能是内部人员或外部施工人员");
    }

    static List<Holder> parse(Object raw) {
        List<Holder> holders = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                add(holders, item);
            }
            return holders;
        }
        if (raw instanceof String text && text.trim().startsWith("[")) {
            Object parsed = cn.cheers.x.framework.common.util.json.JsonUtils.parseObject(text, List.class);
            return parsed instanceof List<?> ? parse(parsed) : List.of();
        }
        return holders;
    }

    private static void add(List<Holder> holders, Object item) {
        if (!(item instanceof Map<?, ?> map)) {
            throw new ServiceException(400, "持证人要写明是内部人员还是外部施工人员，以及人员编号");
        }
        String kind = text(map.get("holderKind"));
        if (kind.isEmpty()) {
            kind = text(map.get("holder_kind"));
        }
        String person = text(map.get("personId"));
        if (person.isEmpty()) {
            person = text(map.get("person_id"));
        }
        long personId;
        try {
            personId = Long.parseLong(person);
        } catch (NumberFormatException ex) {
            throw new ServiceException(400, "持证人编号不正确");
        }
        holders.add(new Holder(kind, personId));
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    record Holder(String holderKind, long personId) {
    }
}
