package cn.cheers.x.module.dynamicbusiness.service.quant;

import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.module.dynamicbusiness.controller.admin.model.vo.ModelFieldAssignmentRespVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.EntityRepository;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.PhysicalColumnFilter;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityDedicatedColumnService;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityDedicatedColumnService.PhysicalFieldSpec;
import cn.cheers.x.module.dynamicbusiness.service.model.ModelFieldAssignmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 把选股要用的数写到股票这一行。
 * 负责：财报写入后抄最新一期比率并重算市盈率、市净率。日线写入后重算 RSI、均线、近 20 日涨跌和最新收盘。已有股票可整批补齐一次。
 * 不管什么：不改财报每一期的原值。不在打开选股页时调用。
 * 禁止：缺字段时编一个数写进去。净利润为 0 或没有净利润时写市盈率。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuantScreenMetricService {

    private static final String SECURITY = "quant_security";
    private static final String REPORT = "quant_financial_report";
    private static final String BAR = "quant_daily_bar";
    private static final int PAGE_SIZE = 1000;
    private static final int LOAD_BATCH = 400;

    private static final List<String> SECURITY_FIELDS = List.of(
            "总市值", "证券类别", "净利润率", "净资产收益率", "营业收入增长率", "净利润增长率",
            "市盈率", "市净率", "最新收盘", "指标交易日", "RSI", "20日均线", "60日均线", "近20日涨跌");
    private static final List<String> REPORT_FIELDS = List.of(
            "证券", "报告期", "净利润", "净资产", "净利润率", "净资产收益率", "营业收入增长率", "净利润增长率");
    private static final List<String> BAR_FIELDS = List.of("证券", "交易日", "收盘价");

    private final EntityRepository entityRepository;
    private final ModelMapper modelMapper;
    private final ModelFieldAssignmentService modelFieldAssignmentService;
    private final EntityDedicatedColumnService entityDedicatedColumnService;

    private final Map<Long, Map<String, String>> codesByModel = new HashMap<>();

    /** 补齐当前租户里已有的股票。返回写过的股票数。 */
    public int rebuildAll() {
        long modelId = requireModelId(SECURITY);
        List<Long> ids = pageIds(modelId, SECURITY, null);
        Map<String, String> securityCodes = codes(modelId, SECURITY_FIELDS);
        String reportColumn = columnOf(REPORT, codes(requireModelId(REPORT), REPORT_FIELDS).get("证券"));
        String barColumn = columnOf(BAR, codes(requireModelId(BAR), BAR_FIELDS).get("证券"));
        int updated = 0;
        for (int offset = 0; offset < ids.size(); offset += LOAD_BATCH) {
            List<Long> slice = ids.subList(offset, Math.min(offset + LOAD_BATCH, ids.size()));
            Map<Long, ReportView> latest = latestAmong(slice, reportColumn);
            Map<Long, List<BarPoint>> bars = barsAmong(slice, barColumn);
            List<EntityDO> rows = entityRepository.findByIds(slice, SECURITY);
            List<EntityDO> changed = new ArrayList<>();
            for (EntityDO row : rows) {
                if (row == null || row.getId() == null || isIndex(row, securityCodes)) {
                    continue;
                }
                List<BarPoint> points = bars.getOrDefault(row.getId(), List.of());
                List<Double> closes = points.stream().map(BarPoint::close).toList();
                String lastDate = points.isEmpty() ? null : points.get(points.size() - 1).date();
                apply(row, securityCodes, latest.get(row.getId()), closes, lastDate);
                row.setEntityTypeCode(SECURITY);
                changed.add(row);
            }
            if (!changed.isEmpty()) {
                entityRepository.updateBatch(changed);
                updated += changed.size();
            }
        }
        log.info("[quant-screen] 已写入 {} 只股票的筛选数", updated);
        return updated;
    }

    /** 这一只股票的财报或日线刚写入。只重算这一只。 */
    public void refresh(long securityId) {
        EntityDO security = entityRepository.findById(securityId, SECURITY);
        if (security == null) {
            return;
        }
        Map<String, String> securityCodes = codes(security.getModelId(), SECURITY_FIELDS);
        if (isIndex(security, securityCodes)) {
            return;
        }
        ReportView report = latestReport(securityId);
        List<BarPoint> bars = barsOf(securityId);
        List<Double> closes = bars.stream().map(BarPoint::close).toList();
        String lastDate = bars.isEmpty() ? null : bars.get(bars.size() - 1).date();
        apply(security, securityCodes, report, closes, lastDate);
        security.setEntityTypeCode(SECURITY);
        entityRepository.update(security);
    }

    /** 从刚写入的财报或日线行上认出股票编号。认不出就跳过。 */
    public Long securityIdOf(String entityTypeCode, Long entityId) {
        if (entityId == null || !StringUtils.hasText(entityTypeCode)) {
            return null;
        }
        String type = entityTypeCode.trim();
        if (!REPORT.equals(type) && !BAR.equals(type)) {
            return null;
        }
        List<EntityDO> rows = entityRepository.findByIdsWithDedicatedBaseFields(List.of(entityId), type);
        if (rows.isEmpty()) {
            return null;
        }
        EntityDO row = rows.get(0);
        String name = REPORT.equals(type) ? "证券" : "证券";
        Map<String, String> fieldCodes = codes(row.getModelId(), REPORT.equals(type) ? REPORT_FIELDS : BAR_FIELDS);
        return longValue(read(row, fieldCodes.get(name)));
    }

    private void apply(EntityDO security, Map<String, String> codes, ReportView report, List<Double> closes, String lastDate) {
        Map<String, Object> custom = new LinkedHashMap<>();
        if (security.getCustomFields() != null) {
            custom.putAll(security.getCustomFields());
        }
        Double cap = number(custom.get(codes.get("总市值")));
        put(custom, codes, "净利润率", report == null ? null : report.margin());
        put(custom, codes, "净资产收益率", report == null ? null : report.roe());
        put(custom, codes, "营业收入增长率", report == null ? null : report.revenueGrowth());
        put(custom, codes, "净利润增长率", report == null ? null : report.profitGrowth());
        put(custom, codes, "市盈率", QuantScreenMetricMath.pe(cap, report == null ? null : report.profit()));
        put(custom, codes, "市净率", QuantScreenMetricMath.pb(cap, report == null ? null : report.equity()));
        List<Double> series = closes == null ? List.of() : closes;
        put(custom, codes, "最新收盘", series.isEmpty() ? null : series.get(series.size() - 1));
        put(custom, codes, "指标交易日", lastDate);
        put(custom, codes, "RSI", QuantScreenMetricMath.rsi(series));
        put(custom, codes, "20日均线", QuantScreenMetricMath.simpleMovingAverage(series, 20));
        put(custom, codes, "60日均线", QuantScreenMetricMath.simpleMovingAverage(series, 60));
        put(custom, codes, "近20日涨跌", QuantScreenMetricMath.changePercent(series));
        security.setCustomFields(custom);
    }

    private Map<Long, ReportView> latestAmong(List<Long> securityIds, String column) {
        long modelId = requireModelId(REPORT);
        Map<String, String> fieldCodes = codes(modelId, REPORT_FIELDS);
        Map<Long, ReportView> latest = new HashMap<>();
        for (EntityDO row : loadFiltered(modelId, REPORT, column, securityIds)) {
            ReportView view = reportView(row, fieldCodes);
            if (view == null) {
                continue;
            }
            ReportView previous = latest.get(view.securityId());
            if (previous == null || view.date().compareTo(previous.date()) > 0
                    || (view.date().equals(previous.date()) && view.reportId() > previous.reportId())) {
                latest.put(view.securityId(), view);
            }
        }
        return latest;
    }

    private ReportView latestReport(long securityId) {
        long modelId = requireModelId(REPORT);
        Map<String, String> fieldCodes = codes(modelId, REPORT_FIELDS);
        String column = columnOf(REPORT, fieldCodes.get("证券"));
        ReportView latest = null;
        for (EntityDO row : loadFiltered(modelId, REPORT, column, securityId)) {
            ReportView view = reportView(row, fieldCodes);
            if (view == null) {
                continue;
            }
            if (latest == null || view.date().compareTo(latest.date()) > 0) {
                latest = view;
            }
        }
        return latest;
    }

    private Map<Long, List<BarPoint>> barsAmong(List<Long> securityIds, String column) {
        long modelId = requireModelId(BAR);
        Map<String, String> fieldCodes = codes(modelId, BAR_FIELDS);
        Map<Long, List<BarPoint>> grouped = new HashMap<>();
        for (EntityDO row : loadFiltered(modelId, BAR, column, securityIds)) {
            BarPoint point = barPoint(row, fieldCodes);
            if (point == null) {
                continue;
            }
            grouped.computeIfAbsent(point.securityId(), key -> new ArrayList<>()).add(point);
        }
        for (List<BarPoint> points : grouped.values()) {
            points.sort(Comparator.comparing(BarPoint::date));
        }
        return grouped;
    }

    private List<BarPoint> barsOf(long securityId) {
        long modelId = requireModelId(BAR);
        Map<String, String> fieldCodes = codes(modelId, BAR_FIELDS);
        String column = columnOf(BAR, fieldCodes.get("证券"));
        List<BarPoint> points = new ArrayList<>();
        for (EntityDO row : loadFiltered(modelId, BAR, column, securityId)) {
            BarPoint point = barPoint(row, fieldCodes);
            if (point != null) {
                points.add(point);
            }
        }
        points.sort(Comparator.comparing(BarPoint::date));
        return points;
    }

    private List<EntityDO> loadFiltered(long modelId, String type, String column, long securityId) {
        return loadFiltered(modelId, type, column, List.of(securityId));
    }

    private List<EntityDO> loadFiltered(long modelId, String type, String column, List<Long> securityIds) {
        List<Long> ids = pageIds(modelId, type, new PhysicalColumnFilter(column, "IN", securityIds));
        List<EntityDO> rows = new ArrayList<>();
        for (int offset = 0; offset < ids.size(); offset += LOAD_BATCH) {
            rows.addAll(entityRepository.findByIdsWithDedicatedBaseFields(
                    ids.subList(offset, Math.min(offset + LOAD_BATCH, ids.size())), type));
        }
        return rows;
    }

    private List<Long> pageIds(long modelId, String type, PhysicalColumnFilter filter) {
        List<PhysicalColumnFilter> filters = filter == null ? null : List.of(filter);
        List<Long> ids = new ArrayList<>();
        int pageNo = 1;
        while (true) {
            PageResult<Long> page = entityRepository.findPageIdsByModelIds(
                    List.of(modelId), type, null, null, null, pageNo, PAGE_SIZE, "id", true, filters);
            List<Long> slice = page.getList() == null ? List.of() : page.getList();
            ids.addAll(slice);
            long total = page.getTotal() == null ? ids.size() : page.getTotal();
            if (slice.size() < PAGE_SIZE || ids.size() >= total) {
                return ids;
            }
            pageNo++;
        }
    }

    private ReportView reportView(EntityDO row, Map<String, String> codes) {
        Long securityId = longValue(read(row, codes.get("证券")));
        String date = day(read(row, codes.get("报告期")));
        if (securityId == null || date.length() != 10 || row.getId() == null) {
            return null;
        }
        return new ReportView(row.getId(), securityId, date,
                number(read(row, codes.get("净利润"))),
                number(read(row, codes.get("净资产"))),
                number(read(row, codes.get("净利润率"))),
                number(read(row, codes.get("净资产收益率"))),
                number(read(row, codes.get("营业收入增长率"))),
                number(read(row, codes.get("净利润增长率"))));
    }

    private BarPoint barPoint(EntityDO row, Map<String, String> codes) {
        Long securityId = longValue(read(row, codes.get("证券")));
        String date = day(read(row, codes.get("交易日")));
        Double close = number(read(row, codes.get("收盘价")));
        if (securityId == null || date.length() != 10 || close == null || !(close > 0)) {
            return null;
        }
        return new BarPoint(securityId, date, close);
    }

    private boolean isIndex(EntityDO security, Map<String, String> codes) {
        Object kind = security.getCustomFields() == null ? null : security.getCustomFields().get(codes.get("证券类别"));
        return kind != null && "index".equalsIgnoreCase(String.valueOf(kind).trim());
    }

    private synchronized Map<String, String> codes(Long modelId, List<String> names) {
        Map<String, String> cached = codesByModel.get(modelId);
        if (cached == null) {
            cached = new HashMap<>();
            for (ModelFieldAssignmentRespVO assignment : modelFieldAssignmentService.getModelFields(modelId)) {
                if (assignment.getField() == null || !StringUtils.hasText(assignment.getField().getName())) {
                    continue;
                }
                String code = StringUtils.hasText(assignment.getFieldCode())
                        ? assignment.getFieldCode() : assignment.getField().getCode();
                if (StringUtils.hasText(code)) {
                    cached.put(assignment.getField().getName().trim(), code.trim());
                }
            }
            codesByModel.put(modelId, cached);
        }
        List<String> missing = new ArrayList<>();
        for (String name : names) {
            if (!cached.containsKey(name)) {
                missing.add(name);
            }
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException("缺字段：" + String.join("、", missing));
        }
        return cached;
    }

    private long requireModelId(String entityTypeCode) {
        List<ModelDO> models = modelMapper.selectByEntityTypeCode(entityTypeCode);
        for (ModelDO model : models) {
            if (model.getId() != null && model.getId() > 0) {
                return model.getId();
            }
        }
        throw new IllegalStateException("这个目录还没有型号：" + entityTypeCode);
    }

    private String columnOf(String entityTypeCode, String fieldCode) {
        for (PhysicalFieldSpec spec : entityDedicatedColumnService.listEnabledPhysicalFields(entityTypeCode)) {
            if (fieldCode.equals(spec.fieldCode())) {
                return spec.columnName();
            }
        }
        throw new IllegalStateException("缺专用列：" + fieldCode);
    }

    private static void put(Map<String, Object> custom, Map<String, String> codes, String name, Object value) {
        String code = codes.get(name);
        if (value == null) {
            custom.remove(code);
        } else {
            custom.put(code, value);
        }
    }

    private static Object read(EntityDO row, String fieldCode) {
        if (row.getDedicatedBaseFieldValues() != null && row.getDedicatedBaseFieldValues().get(fieldCode) != null) {
            return row.getDedicatedBaseFieldValues().get(fieldCode);
        }
        if (row.getCustomFields() == null) {
            return null;
        }
        return row.getCustomFields().get(fieldCode);
    }

    private static Double number(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            double parsed = number.doubleValue();
            return Double.isFinite(parsed) ? parsed : null;
        }
        try {
            double parsed = Double.parseDouble(String.valueOf(value).trim());
            return Double.isFinite(parsed) ? parsed : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Long longValue(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof Map<?, ?> map && map.get("id") != null) {
            return longValue(map.get("id"));
        }
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String day(Object value) {
        if (value instanceof LocalDate date) {
            return date.toString();
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().toString();
        }
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value).trim();
        return text.length() >= 10 ? text.substring(0, 10) : "";
    }

    private record ReportView(long reportId, long securityId, String date, Double profit, Double equity,
                              Double margin, Double roe, Double revenueGrowth, Double profitGrowth) {
    }

    private record BarPoint(long securityId, String date, double close) {
    }
}
