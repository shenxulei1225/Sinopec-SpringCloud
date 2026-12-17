package cn.cheers.x.module.dynamicbusiness.service.tenantmenu;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenantPortalMenuServiceImplTest {

    @Test
    void quantPagesAreTopLevelAndRankingStaysOffTheBar() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("quant-stock", "量化选股",
                        page("quant-home", "行情中心"),
                        page("quant-screen", "智能选股"),
                        page("quant-model", "量化分析模型"))
        ));
        assertEquals(List.of("行情中心", "智能选股"),
                nodes.stream().map(TenantPortalMenuNode::title).toList());
        assertEquals(List.of("quant-home", "quant-screen"),
                nodes.stream().map(TenantPortalMenuNode::pageCode).toList());
        assertTrue(nodes.stream().allMatch(node -> node.children().isEmpty()));
    }

    @Test
    void quantMenuListsTenTopLevelModules() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("quant-stock", "量化选股",
                        page("quant-home", "行情中心"),
                        page("quant-map", "市场地图"),
                        page("quant-screen", "智能选股"),
                        page("quant-analysis", "个股行情"),
                        page("quant-strategy", "策略中心"),
                        page("quant-backtest", "策略回测"),
                        page("quant-fundamental", "基本面分析"),
                        page("quant-watch", "自选与监控"),
                        page("quant-data", "数据与系统"),
                        page("quant-data-source", "数据源"),
                        page("quant-model", "量化分析模型"),
                        page("quant-rebalance", "调仓"))
        ));
        assertEquals(List.of("行情中心", "市场地图", "智能选股", "个股行情", "策略中心", "策略回测", "基本面分析", "自选与监控", "数据与系统", "数据源"),
                nodes.stream().map(TenantPortalMenuNode::title).toList());
        assertTrue(nodes.stream().allMatch(node -> node.children().isEmpty()));
    }

    @Test
    void liveMonitorIsItselfALevelOnePage() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("station-live-monitor", "场站实时监控", page("live-monitor", "场站实时监控"))
        ));
        assertEquals(1, nodes.size());
        assertEquals("场站实时监控", nodes.get(0).title());
        assertEquals("live-monitor", nodes.get(0).pageCode());
        assertTrue(nodes.get(0).children().isEmpty());
    }

    @Test
    void oneEmergencyPageStaysInsideTheEmergencyGroup() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("emergency", "应急", page("emergency-event", "应急事件列表"))
        ));
        assertEquals(1, nodes.size());
        assertEquals("应急", nodes.get(0).title());
        assertNull(nodes.get(0).pageCode());
        assertEquals("emergency-event", nodes.get(0).children().get(0).pageCode());
    }

    @Test
    void repairWorkOrderAndEquipmentStaySeparate() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("facility-ops", "场站资产与运维",
                        page("equipment-ledger", "设备台账"),
                        page("spare-parts", "备品备件"),
                        page("fault-ledger", "故障台账"),
                        page("repair-request", "我的报修"),
                        page("repair-accept", "报修受理"),
                        page("work-order-center", "工单中心"),
                        page("work-order-execute", "我的工单"))
        ));
        assertEquals(List.of("管廊管理", "报修管理", "工单"),
                nodes.stream().map(TenantPortalMenuNode::title).toList());
        assertEquals(List.of("设备"),
                nodes.get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals(List.of("设备台账", "备品备件"),
                nodes.get(0).children().get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals(List.of("我的报修", "报修受理", "故障台账"),
                nodes.get(1).children().stream().map(TenantPortalMenuNode::title).toList());
        assertNull(nodes.get(2).pageCode());
        assertEquals(List.of("工单中心", "我的工单"),
                nodes.get(2).children().stream().map(TenantPortalMenuNode::title).toList());
    }

    @Test
    void galleryAndRoadNetworkShareOneGroup() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("pipe-gallery", "管廊", page("gallery-facility", "管廊设施")),
                group("facility-ops", "场站资产与运维",
                        page("station-scene", "三维场景"),
                        page("road-network", "路网管理"))
        ));
        assertEquals(1, nodes.size());
        assertEquals("管廊管理", nodes.get(0).title());
        assertEquals(List.of("构筑物", "三维场景", "路网管理"),
                nodes.get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals(List.of("管廊设施"),
                nodes.get(0).children().get(0).children().stream().map(TenantPortalMenuNode::title).toList());
    }

    @Test
    void galleryCustomerGroupHoldsCorridorCustomerAndBilling() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("pipe-gallery", "管廊",
                        page("gallery-customer", "入廊客户管理"),
                        page("gallery-billing", "收费管理"))
        ));
        assertEquals(1, nodes.size());
        assertEquals("管廊管理", nodes.get(0).title());
        assertEquals(List.of("客户管理"),
                nodes.get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals(List.of("入廊客户管理", "收费管理"),
                nodes.get(0).children().get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals("gallery-customer", nodes.get(0).children().get(0).children().get(0).pageCode());
        assertEquals("gallery-billing", nodes.get(0).children().get(0).children().get(1).pageCode());
    }

    @Test
    void platformPagesStayOffTheDefaultMenu() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("platform-extensions", "平台扩展配置", page("resource-library", "资源库")),
                group("tenant-foundation", "租户底座",
                        page("organization", "组织架构"),
                        page("menu-admin", "菜单管理"),
                        page("data-resources", "数据资源管理"))
        ));
        assertEquals(1, nodes.size());
        assertEquals("系统管理", nodes.get(0).title());
        assertEquals(List.of("组织架构", "菜单管理", "数据资源管理"),
                nodes.get(0).children().stream().map(TenantPortalMenuNode::title).toList());
    }

    @Test
    void securityMenuGroupsPeopleCommAndTechnical() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("security-video", "安防视频",
                        page("security-visitor", "访客登记"),
                        page("security-my-visitors", "我的访客"),
                        page("security-person-location", "人员定位"),
                        page("security-patrol", "巡检"),
                        page("security-phone", "有线电话"),
                        page("security-video", "视频监控"),
                        page("security-alarm", "告警记录"))
        ));
        assertEquals(List.of("安防", "告警管理"),
                nodes.stream().map(TenantPortalMenuNode::title).toList());
        assertEquals("安防", nodes.get(0).title());
        assertEquals(List.of("人防", "通信", "技防", "巡检"),
                nodes.get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals(List.of("访客登记", "我的访客", "人员定位"),
                nodes.get(0).children().get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals(List.of("有线电话"),
                nodes.get(0).children().get(1).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals(List.of("视频监控"),
                nodes.get(0).children().get(2).children().stream().map(TenantPortalMenuNode::title).toList());
        List<TenantPortalMenuNode> alarm = TenantPortalMenuServiceImpl.generate(List.of(
                group("alarm-management", "告警管理",
                        page("security-alarm", "告警记录"),
                        page("security-alarm-rule", "告警规则"),
                        page("alarm-strategy", "告警策略"),
                        page("alarm-linkage", "告警联动"))
        ));
        assertEquals("告警管理", alarm.get(0).title());
        assertEquals(List.of("告警记录", "告警规则", "告警策略", "告警联动"),
                alarm.get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals("security-patrol", nodes.get(0).children().get(3).pageCode());
    }

    @Test
    void lineCatalogsSitUnderLineManagement() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("line-management", "管线管理",
                        page("line-pipeline", "管线"),
                        page("line-pipe", "管网管理"),
                        page("line-structure", "管线构筑物"))
        ));
        assertEquals(1, nodes.size());
        assertEquals("管线管理", nodes.get(0).title());
        assertNull(nodes.get(0).pageCode());
        assertEquals(List.of("管线", "管网管理", "管线构筑物"),
                nodes.get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals(List.of("line-pipeline", "line-pipe", "line-structure"),
                nodes.get(0).children().stream().map(TenantPortalMenuNode::pageCode).toList());
    }

    @Test
    void workManagementIsItsOwnGroup() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("work-management", "作业管理",
                        page("work-person-certificate", "人员资质"),
                        page("work-external-worker", "外部施工人员"),
                        page("work-permit", "作业许可"),
                        page("work-field-record", "现场作业记录"))
        ));
        assertEquals(2, nodes.size());
        assertEquals("作业管理", nodes.get(0).title());
        assertNull(nodes.get(0).pageCode());
        assertEquals(List.of("人员资质", "作业许可", "现场作业记录"),
                nodes.get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals("人员、资质管理", nodes.get(1).title());
        assertEquals(List.of("外部施工人员"),
                nodes.get(1).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals("work-external-worker", nodes.get(1).children().get(0).pageCode());
    }

    @Test
    void workApplySitsUnderWorkManagement() {
        List<TenantPortalMenuNode> nodes = TenantPortalMenuServiceImpl.generate(List.of(
                group("work-management", "作业管理",
                        page("work-apply", "作业申请"),
                        page("work-permit", "作业许可"))
        ));
        assertEquals(1, nodes.size());
        assertEquals("作业管理", nodes.get(0).title());
        assertEquals(List.of("作业申请", "作业许可"),
                nodes.get(0).children().stream().map(TenantPortalMenuNode::title).toList());
        assertEquals("work-apply", nodes.get(0).children().get(0).pageCode());
    }

    private static TenantPortalMenuPageGroup group(String code, String name, TenantPortalMenuPage... pages) {
        return new TenantPortalMenuPageGroup(code, name, List.of(pages));
    }

    private static TenantPortalMenuPage page(String code, String name) {
        return new TenantPortalMenuPage(code, name);
    }
}
