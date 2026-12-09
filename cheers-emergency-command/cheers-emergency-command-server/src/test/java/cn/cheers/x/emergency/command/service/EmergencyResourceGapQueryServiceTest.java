package cn.cheers.x.emergency.command.service;

import cn.cheers.x.emergency.command.controller.admin.vo.EmergencyResourceGapRespVO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityCategoryMembershipDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EmergencyResourceGapQueryServiceTest {

    private static EntityCategoryMembershipDTO membership() {
        EntityCategoryMembershipDTO membership = new EntityCategoryMembershipDTO();
        membership.getCategories().add(node(1L, null, "物资装备"));
        membership.getCategories().add(node(2L, 1L, "灭火器"));
        membership.getCategories().add(node(3L, 1L, "呼吸器"));
        membership.getCategoryIdsByEntity().put(101L, List.of(2L));
        membership.getCategoryIdsByEntity().put(102L, List.of(2L));
        membership.getCategoryIdsByEntity().put(103L, List.of(3L));
        membership.getCategoryIdsByEntity().put(104L, List.of(2L));
        return membership;
    }

    private static EntityCategoryMembershipDTO.Node node(Long id, Long parentId, String name) {
        EntityCategoryMembershipDTO.Node node = new EntityCategoryMembershipDTO.Node();
        node.setId(id);
        node.setParentId(parentId);
        node.setName(name);
        return node;
    }

    private static EntityRespDTO resource(Long id, Object available) {
        EntityRespDTO dto = new EntityRespDTO();
        dto.setId(id);
        Map<String, Object> base = new HashMap<>();
        base.put(EmergencyCommandFields.RESOURCE_AVAILABLE, available);
        dto.setBaseFields(base);
        return dto;
    }

    private static final List<EntityRespDTO> STOCK = List.of(
            resource(101L, 4), resource(102L, "3"), resource(103L, 2), resource(104L, null));

    @Test
    void leafCategoryCountsOnlyItsRecords() {
        JSONArray req = JSON.parseArray("[{\"categoryId\":2,\"quantity\":10,\"unit\":\"个\"}]");
        EmergencyResourceGapRespVO.Row row = EmergencyResourceGapQueryService.compareRows(req, membership(), STOCK).get(0);
        assertEquals("灭火器", row.getCategoryName());
        assertEquals(7.0, row.getExisting());
        assertEquals(3.0, row.getGap());
        assertEquals(1, row.getUnfilledCount());
        assertEquals("个", row.getUnit());
    }

    @Test
    void parentCategoryIncludesDescendants() {
        JSONArray req = JSON.parseArray("[{\"categoryId\":1,\"quantity\":5}]");
        EmergencyResourceGapRespVO.Row row = EmergencyResourceGapQueryService.compareRows(req, membership(), STOCK).get(0);
        assertEquals(9.0, row.getExisting());
        assertEquals(0.0, row.getGap());
    }

    @Test
    void deletedCategoryIsMarked() {
        JSONArray req = JSON.parseArray("[{\"categoryId\":99,\"quantity\":5}]");
        EmergencyResourceGapRespVO.Row row = EmergencyResourceGapQueryService.compareRows(req, membership(), STOCK).get(0);
        assertEquals("资源类型不存在", row.getNotice());
        assertNull(row.getExisting());
    }

    @Test
    void unknownFacilityLeavesOnlyRequired() {
        JSONArray req = JSON.parseArray("[{\"categoryId\":2,\"quantity\":10}]");
        EmergencyResourceGapRespVO.Row row = EmergencyResourceGapQueryService.compareRows(req, membership(), null).get(0);
        assertEquals(10.0, row.getRequired());
        assertNull(row.getExisting());
        assertNull(row.getGap());
    }
}
