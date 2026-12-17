package cn.cheers.x.module.dynamicbusiness.service.quant;

import cn.cheers.x.module.dynamicbusiness.controller.admin.model.vo.ModelFieldAssignmentRespVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityDedicatedColumnService;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityDedicatedColumnService.PhysicalFieldSpec;
import cn.cheers.x.module.dynamicbusiness.service.model.ModelFieldAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 行情中心「同步数据」要看的三行进度。
 * 负责：按已经写入的股票、财报和日线数出三行。财报正在写入时带上当前代码和名称。
 * 不管什么：不启动补数，不授予写入权限，不新建目录。
 * 禁止：打开行情中心时调用。已经在补财报时再开一遍。
 */
@Service
@RequiredArgsConstructor
public class QuantSyncStatusService {

    private static final String SECURITY = "quant_security";
    private static final String REPORT = "quant_financial_report";
    private static final String BAR = "quant_daily_bar";
    private static final int RECENT_SECONDS = 120;
    private static final Pattern TABLE_NAME = Pattern.compile("^ent_[a-z0-9_]+$");
    private static final Pattern COLUMN_NAME = Pattern.compile("^f_[a-z0-9_]+$");
    private static final Pattern JSON_KEY = Pattern.compile("^F-[a-z0-9]+$");

    private final JdbcTemplate jdbcTemplate;
    private final EntityTableNameHandler entityTableNameHandler;
    private final ModelMapper modelMapper;
    private final ModelFieldAssignmentService modelFieldAssignmentService;
    private final EntityDedicatedColumnService entityDedicatedColumnService;

    private volatile Layout layout;

    /**
     * 三行进度。
     * 财报的总数是股票只数，完成数是最新一期已经有净资产的只数。
     * 日线、总市值和行业的总数是还缺的只数。
     * 补数进程还在，或近两分钟有财报写入时，财报这一行是正在写入。
     * 进程记下的当前股票优先显示。
     */
    public QuantSyncStatus status() {
        Layout columns = layout();
        int stocks = countStocks(columns);
        int financialDone = countFinancialDone(columns);
        int dailyMissing = countDailyMissing(columns);
        int profileMissing = countProfileMissing(columns);
        Current current = currentFinancial(columns);
        List<QuantSyncStatus.Lane> lanes = new ArrayList<>();
        lanes.add(financialLane(financialDone, stocks, current));
        lanes.add(gapLane("daily", "日线", dailyMissing));
        lanes.add(profileLane(profileMissing));
        return new QuantSyncStatus(lanes);
    }

    private QuantSyncStatus.Lane financialLane(int done, int total, Current current) {
        QuantFinancialSyncProcess.Stock marked = QuantFinancialSyncProcess.currentStock();
        boolean alive = QuantFinancialSyncProcess.alive();
        String code = marked != null ? marked.code() : (current == null ? "" : current.code());
        String name = marked != null ? marked.name() : (current == null ? "" : current.name());
        String state;
        if (alive || current != null) {
            state = "running";
        } else if (total > 0 && done >= total) {
            state = "done";
        } else {
            state = "idle";
        }
        return new QuantSyncStatus.Lane("financial", "财报", done, total, state, code, name);
    }

    /** 正在补时用补数程序记下的已补数量和当前股票。停住时总数仍是还缺的只数。 */
    private QuantSyncStatus.Lane profileLane(int missing) {
        if (!QuantProfileSyncProcess.alive()) {
            return gapLane("profile", "总市值和行业", missing);
        }
        QuantProfileSyncProcess.Progress progress = QuantProfileSyncProcess.progress();
        int total = progress == null ? missing : progress.total();
        int done = progress == null ? 0 : progress.done();
        String code = progress == null ? "" : progress.code();
        String name = progress == null ? "" : progress.name();
        return new QuantSyncStatus.Lane("profile", "总市值和行业", done, total, "running", code, name);
    }

    /** 缺口为 0 时这一行完成。还缺时总数就是缺口，完成数是 0，表示还没另开这一项。 */
    private static QuantSyncStatus.Lane gapLane(String code, String label, int missing) {
        if (missing <= 0) {
            return new QuantSyncStatus.Lane(code, label, 0, 0, "done", "", "");
        }
        return new QuantSyncStatus.Lane(code, label, 0, missing, "idle", "", "");
    }

    private int countStocks(Layout columns) {
        String sql = "SELECT COUNT(*) FROM dynamicbusiness." + columns.securityTable()
                + " WHERE deleted = false AND COALESCE(custom_fields ->> ?, '') <> 'index'";
        return count(sql, columns.kindKey());
    }

    private int countFinancialDone(Layout columns) {
        String sql = "SELECT COUNT(*) FROM ("
                + " SELECT DISTINCT ON (r." + columns.reportSecurityColumn() + ") r.custom_fields, s.custom_fields AS stock_fields"
                + " FROM dynamicbusiness." + columns.reportTable() + " r"
                + " JOIN dynamicbusiness." + columns.securityTable() + " s ON s.id = r." + columns.reportSecurityColumn()
                + " WHERE r.deleted = false AND s.deleted = false AND r." + columns.reportSecurityColumn() + " IS NOT NULL"
                + " ORDER BY r." + columns.reportSecurityColumn() + ", r." + columns.reportPeriodColumn() + " DESC NULLS LAST, r.id DESC"
                + ") latest WHERE jsonb_exists(latest.custom_fields, ?) AND COALESCE(latest.stock_fields ->> ?, '') <> 'index'";
        return count(sql, columns.equityKey(), columns.kindKey());
    }

    private int countDailyMissing(Layout columns) {
        String sql = "SELECT COUNT(*) FROM dynamicbusiness." + columns.securityTable() + " s"
                + " WHERE s.deleted = false AND COALESCE(s.custom_fields ->> ?, '') <> 'index'"
                + " AND NOT EXISTS (SELECT 1 FROM dynamicbusiness." + columns.barTable() + " b"
                + " WHERE b.deleted = false AND b." + columns.barSecurityColumn() + " = s.id)";
        return count(sql, columns.kindKey());
    }

    private int countProfileMissing(Layout columns) {
        String sql = "SELECT COUNT(*) FROM dynamicbusiness." + columns.securityTable()
                + " WHERE deleted = false AND COALESCE(custom_fields ->> ?, '') <> 'index'"
                + " AND (COALESCE(custom_fields ->> ?, '') = '' OR COALESCE(custom_fields ->> ?, '') = '')";
        return count(sql, columns.kindKey(), columns.capKey(), columns.industryKey());
    }

    private Current currentFinancial(Layout columns) {
        String sql = "SELECT s." + columns.securityCodeColumn() + ", s." + columns.securityNameColumn()
                + " FROM dynamicbusiness." + columns.reportTable() + " r"
                + " JOIN dynamicbusiness." + columns.securityTable() + " s ON s.id = r." + columns.reportSecurityColumn()
                + " WHERE r.deleted = false AND GREATEST(r.update_time, r.create_time) > now() - make_interval(secs => ?)"
                + " ORDER BY GREATEST(r.update_time, r.create_time) DESC LIMIT 1";
        List<Current> rows = jdbcTemplate.query(sql, (rs, rowNum) -> new Current(
                text(rs.getString(1)), text(rs.getString(2))), RECENT_SECONDS);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private int count(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    private Layout layout() {
        Layout current = layout;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (layout == null) {
                layout = resolve();
            }
            return layout;
        }
    }

    private Layout resolve() {
        Map<String, String> security = codes(SECURITY, List.of("证券类别", "总市值", "行业", "证券代码", "证券名称"));
        Map<String, String> report = codes(REPORT, List.of("证券", "报告期", "净资产"));
        Map<String, String> bar = codes(BAR, List.of("证券"));
        return new Layout(
                table(SECURITY),
                table(REPORT),
                table(BAR),
                column(SECURITY, security.get("证券代码")),
                column(SECURITY, security.get("证券名称")),
                column(REPORT, report.get("证券")),
                column(REPORT, report.get("报告期")),
                column(BAR, bar.get("证券")),
                jsonKey(security.get("证券类别")),
                jsonKey(security.get("总市值")),
                jsonKey(security.get("行业")),
                jsonKey(report.get("净资产")));
    }

    private Map<String, String> codes(String entityTypeCode, List<String> names) {
        Map<String, String> found = new HashMap<>();
        for (ModelFieldAssignmentRespVO assignment : modelFieldAssignmentService.getModelFields(requireModelId(entityTypeCode))) {
            if (assignment.getField() == null || !StringUtils.hasText(assignment.getField().getName())) {
                continue;
            }
            String code = StringUtils.hasText(assignment.getFieldCode())
                    ? assignment.getFieldCode() : assignment.getField().getCode();
            if (StringUtils.hasText(code)) {
                found.put(assignment.getField().getName().trim(), code.trim());
            }
        }
        List<String> missing = new ArrayList<>();
        for (String name : names) {
            if (!found.containsKey(name)) {
                missing.add(name);
            }
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException("缺字段：" + String.join("、", missing));
        }
        return found;
    }

    private long requireModelId(String entityTypeCode) {
        for (ModelDO model : modelMapper.selectByEntityTypeCode(entityTypeCode)) {
            if (model.getId() != null && model.getId() > 0) {
                return model.getId();
            }
        }
        throw new IllegalStateException("这个目录还没有型号：" + entityTypeCode);
    }

    private String table(String entityTypeCode) {
        String name = entityTableNameHandler.resolvePhysicalTableName(entityTypeCode);
        if (!StringUtils.hasText(name) || !TABLE_NAME.matcher(name).matches()) {
            throw new IllegalStateException("目录还没有专用表：" + entityTypeCode);
        }
        return name;
    }

    private String column(String entityTypeCode, String fieldCode) {
        for (PhysicalFieldSpec spec : entityDedicatedColumnService.listEnabledPhysicalFields(entityTypeCode)) {
            if (fieldCode.equals(spec.fieldCode()) && COLUMN_NAME.matcher(spec.columnName()).matches()) {
                return spec.columnName();
            }
        }
        throw new IllegalStateException("缺专用列：" + fieldCode);
    }

    private static String jsonKey(String fieldCode) {
        if (fieldCode == null || !JSON_KEY.matcher(fieldCode).matches()) {
            throw new IllegalStateException("字段编码不能用来查进度：" + fieldCode);
        }
        return fieldCode;
    }

    private static String text(String value) {
        return value == null ? "" : value.trim();
    }

    private record Layout(
            String securityTable,
            String reportTable,
            String barTable,
            String securityCodeColumn,
            String securityNameColumn,
            String reportSecurityColumn,
            String reportPeriodColumn,
            String barSecurityColumn,
            String kindKey,
            String capKey,
            String industryKey,
            String equityKey) {
    }

    private record Current(String code, String name) {
    }
}
