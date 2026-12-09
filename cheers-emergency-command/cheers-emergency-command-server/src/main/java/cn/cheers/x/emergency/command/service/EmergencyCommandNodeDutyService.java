package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandNodeDutyRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandNodeDutySaveReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyCommandNodeSaveReqVO;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 应急指挥里小组和部门的职务。
 *
 * 管什么：应急指挥人员配置「应急指挥机构职务管理」页签的增删改查。预案下拉读这份名单。
 * 一份预案看到自己的小组和办公室。同一名称挂在多份预案上时，职务仍是同一份。
 * 不管什么：不选人。人在同一页的「人员配置」里按部门配分管领导、经理、副经理。
 * 禁止：打开页面时发现没有节点就插入。名单只在这里保存，或由迁移写入。
 */
@Service
public class EmergencyCommandNodeDutyService {

    @Resource
    private JdbcTemplate jdbcTemplate;

    public List<EmergencyCommandNodeDutyRespVO> list() {
        Long tenantId = tenantId();
        Map<Long, EmergencyCommandNodeDutyRespVO> nodes = new LinkedHashMap<>();
        jdbcTemplate.query(
                """
                        SELECT id, node_kind, node_name
                        FROM dynamicbusiness.emergency_command_node
                        WHERE tenant_id = ? AND deleted = FALSE
                        ORDER BY sort_no, id
                        """,
                rs -> {
                    EmergencyCommandNodeDutyRespVO node = new EmergencyCommandNodeDutyRespVO();
                    node.setId(rs.getLong("id"));
                    node.setKind(rs.getString("node_kind"));
                    node.setName(rs.getString("node_name"));
                    nodes.put(node.getId(), node);
                },
                tenantId);
        if (nodes.isEmpty()) {
            return List.of();
        }
        jdbcTemplate.query(
                """
                        SELECT node_id, plan_id
                        FROM dynamicbusiness.emergency_command_node_plan
                        WHERE tenant_id = ? AND deleted = FALSE
                        """,
                rs -> {
                    EmergencyCommandNodeDutyRespVO node = nodes.get(rs.getLong("node_id"));
                    if (node != null) {
                        node.getPlanIds().add(rs.getLong("plan_id"));
                    }
                },
                tenantId);
        jdbcTemplate.query(
                """
                        SELECT id, node_id, duty_name, repeatable
                        FROM dynamicbusiness.emergency_command_node_duty
                        WHERE tenant_id = ? AND deleted = FALSE
                        ORDER BY sort_no, id
                        """,
                rs -> {
                    EmergencyCommandNodeDutyRespVO node = nodes.get(rs.getLong("node_id"));
                    if (node == null) {
                        return;
                    }
                    EmergencyCommandNodeDutyRespVO.Duty duty = new EmergencyCommandNodeDutyRespVO.Duty();
                    duty.setId(rs.getLong("id"));
                    duty.setName(rs.getString("duty_name"));
                    duty.setRepeatable(rs.getBoolean("repeatable"));
                    node.getDuties().add(duty);
                },
                tenantId);
        return new ArrayList<>(nodes.values());
    }

    public void addNode(EmergencyCommandNodeSaveReqVO req) {
        Long tenantId = tenantId();
        String kind = kindOf(req.getKind());
        String name = text(req.getName());
        Integer exists = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM dynamicbusiness.emergency_command_node
                        WHERE tenant_id = ? AND node_name = ? AND deleted = FALSE
                        """,
                Integer.class, tenantId, name);
        if (exists != null && exists > 0) {
            if (req.getPlanId() == null) {
                throw new ServiceException(400, "已经有这个节点");
            }
            Long nodeId = jdbcTemplate.queryForObject(
                    """
                            SELECT id FROM dynamicbusiness.emergency_command_node
                            WHERE tenant_id = ? AND node_name = ? AND deleted = FALSE
                            """,
                    Long.class, tenantId, name);
            linkPlan(tenantId, nodeId, req.getPlanId());
            return;
        }
        Integer sortNo = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(sort_no), 0) + 1 FROM dynamicbusiness.emergency_command_node WHERE tenant_id = ?",
                Integer.class, tenantId);
        jdbcTemplate.update(
                """
                        INSERT INTO dynamicbusiness.emergency_command_node
                            (tenant_id, node_kind, node_name, sort_no)
                        VALUES (?, ?, ?, ?)
                        """,
                tenantId, kind, name, sortNo);
        if (req.getPlanId() != null) {
            Long nodeId = jdbcTemplate.queryForObject(
                    """
                            SELECT id FROM dynamicbusiness.emergency_command_node
                            WHERE tenant_id = ? AND node_name = ? AND deleted = FALSE
                            """,
                    Long.class, tenantId, name);
            linkPlan(tenantId, nodeId, req.getPlanId());
        }
    }

    public void addDuty(EmergencyCommandNodeDutySaveReqVO req) {
        Long tenantId = tenantId();
        requireNode(tenantId, req.getNodeId());
        String name = text(req.getName());
        Integer exists = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM dynamicbusiness.emergency_command_node_duty
                        WHERE tenant_id = ? AND node_id = ? AND duty_name = ? AND deleted = FALSE
                        """,
                Integer.class, tenantId, req.getNodeId(), name);
        if (exists != null && exists > 0) {
            throw new ServiceException(400, "这个节点已经有这个职务");
        }
        Integer sortNo = jdbcTemplate.queryForObject(
                """
                        SELECT COALESCE(MAX(sort_no), 0) + 1
                        FROM dynamicbusiness.emergency_command_node_duty
                        WHERE tenant_id = ? AND node_id = ?
                        """,
                Integer.class, tenantId, req.getNodeId());
        jdbcTemplate.update(
                """
                        INSERT INTO dynamicbusiness.emergency_command_node_duty
                            (tenant_id, node_id, duty_name, repeatable, sort_no)
                        VALUES (?, ?, ?, ?, ?)
                        """,
                tenantId, req.getNodeId(), name, Boolean.TRUE.equals(req.getRepeatable()), sortNo);
    }

    public void setRepeatable(Long dutyId, boolean repeatable) {
        int updated = jdbcTemplate.update(
                """
                        UPDATE dynamicbusiness.emergency_command_node_duty
                        SET repeatable = ?
                        WHERE id = ? AND tenant_id = ? AND deleted = FALSE
                        """,
                repeatable, dutyId, tenantId());
        if (updated == 0) {
            throw new ServiceException(400, "没有这条职务");
        }
    }

    public void deleteDuty(Long dutyId) {
        int updated = jdbcTemplate.update(
                """
                        UPDATE dynamicbusiness.emergency_command_node_duty
                        SET deleted = TRUE
                        WHERE id = ? AND tenant_id = ? AND deleted = FALSE
                        """,
                dutyId, tenantId());
        if (updated == 0) {
            throw new ServiceException(400, "没有这条职务");
        }
    }

    public void deleteNode(Long nodeId) {
        Long tenantId = tenantId();
        int updated = jdbcTemplate.update(
                """
                        UPDATE dynamicbusiness.emergency_command_node
                        SET deleted = TRUE
                        WHERE id = ? AND tenant_id = ? AND deleted = FALSE
                        """,
                nodeId, tenantId);
        if (updated == 0) {
            throw new ServiceException(400, "没有这个节点");
        }
        jdbcTemplate.update(
                """
                        UPDATE dynamicbusiness.emergency_command_node_duty
                        SET deleted = TRUE
                        WHERE node_id = ? AND tenant_id = ? AND deleted = FALSE
                        """,
                nodeId, tenantId);
        jdbcTemplate.update(
                """
                        UPDATE dynamicbusiness.emergency_command_node_plan
                        SET deleted = TRUE
                        WHERE node_id = ? AND tenant_id = ? AND deleted = FALSE
                        """,
                nodeId, tenantId);
    }

    private void linkPlan(Long tenantId, Long nodeId, Long planId) {
        Integer count = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM dynamicbusiness.emergency_command_node_plan
                        WHERE tenant_id = ? AND node_id = ? AND plan_id = ? AND deleted = FALSE
                        """,
                Integer.class, tenantId, nodeId, planId);
        if (count != null && count > 0) {
            return;
        }
        jdbcTemplate.update(
                """
                        INSERT INTO dynamicbusiness.emergency_command_node_plan (tenant_id, node_id, plan_id)
                        VALUES (?, ?, ?)
                        """,
                tenantId, nodeId, planId);
    }

    private void requireNode(Long tenantId, Long nodeId) {
        Integer count = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM dynamicbusiness.emergency_command_node
                        WHERE id = ? AND tenant_id = ? AND deleted = FALSE
                        """,
                Integer.class, nodeId, tenantId);
        if (count == null || count == 0) {
            throw new ServiceException(400, "没有这个节点");
        }
    }

    public void renameDuty(Long dutyId, String name) {
        Long tenantId = tenantId();
        String next = text(name);
        List<Long> nodeIds = jdbcTemplate.query(
                """
                        SELECT node_id FROM dynamicbusiness.emergency_command_node_duty
                        WHERE id = ? AND tenant_id = ? AND deleted = FALSE
                        """,
                (rs, rowNum) -> rs.getLong("node_id"),
                dutyId, tenantId);
        if (nodeIds.isEmpty()) {
            throw new ServiceException(400, "没有这条职务");
        }
        Long nodeId = nodeIds.get(0);
        Integer exists = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM dynamicbusiness.emergency_command_node_duty
                        WHERE tenant_id = ? AND node_id = ? AND duty_name = ? AND id <> ? AND deleted = FALSE
                        """,
                Integer.class, tenantId, nodeId, next, dutyId);
        if (exists != null && exists > 0) {
            throw new ServiceException(400, "这个节点已经有这个职务");
        }
        jdbcTemplate.update(
                """
                        UPDATE dynamicbusiness.emergency_command_node_duty
                        SET duty_name = ?
                        WHERE id = ? AND tenant_id = ? AND deleted = FALSE
                        """,
                next, dutyId, tenantId);
    }

    /** 页面不再区分小组和部门。没传时记成节点。 */
    private static String kindOf(String kind) {
        if (kind == null || kind.trim().isEmpty()) {
            return "节点";
        }
        return kind.trim();
    }

    private static String text(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new ServiceException(400, "名称不能为空");
        }
        return trimmed;
    }

    private static Long tenantId() {
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId == null || tenantId <= 0) {
            throw new ServiceException(400, "没有当前租户");
        }
        return tenantId;
    }
}
