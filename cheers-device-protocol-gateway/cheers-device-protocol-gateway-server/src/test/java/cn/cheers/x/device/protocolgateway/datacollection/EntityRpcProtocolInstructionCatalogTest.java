package cn.cheers.x.device.protocolgateway.datacollection;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.entity.EntityRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 说明书从协议目录读；同一操作码不同说明不猜。
 */
class EntityRpcProtocolInstructionCatalogTest {

    @Test
    void sameOpcodeSameSpec_returnsRows() {
        EntityRpcProtocolInstructionCatalog catalog = catalogWith(
                entity(500202, List.of(row("opcode", "integer", true))),
                entity(500202, List.of(row("opcode", "integer", true)))
        );
        CatalogLookup lookup = catalog.findMainPacket(500202, null);
        assertTrue(lookup.ok());
        assertEquals("opcode", lookup.rows().get(0).path());
    }

    @Test
    void sameOpcodeDifferentSpec_isAmbiguous() {
        EntityRpcProtocolInstructionCatalog catalog = catalogWith(
                entity(200501, List.of(row("opcode", "integer", true))),
                entity(200501, List.of(
                        row("opcode", "integer", true),
                        row("distance", "string", false)
                ))
        );
        CatalogLookup lookup = catalog.findMainPacket(200501, null);
        assertTrue(lookup.error().contains("协议版本"));
    }

    @Test
    void missingOpcode_exposesGap() {
        EntityRpcProtocolInstructionCatalog catalog = catalogWith(
                entity(500202, List.of(row("opcode", "integer", true)))
        );
        assertEquals("找不到该指令的字段说明", catalog.findMainPacket(500103, null).error());
    }

    @Test
    void sameOpcodeDifferentSpec_withDeviceVersion_picksThatBook() {
        EntityRpcProtocolInstructionCatalog catalog = catalogWith(
                entity(200501, List.of("robot-ws"), List.of(row("opcode", "integer", true))),
                entity(200501, List.of("uav-ws"), List.of(
                        row("opcode", "integer", true),
                        row("distance", "string", false)
                ))
        );
        CatalogLookup lookup = catalog.findMainPacket(200501, "uav-ws");
        assertTrue(lookup.ok());
        assertEquals(2, lookup.rows().size());
    }

    @Test
    void inboundSuccess_isItsOwnVolume() {
        EntityRespDTO dto = new EntityRespDTO();
        dto.setCustomFields(Map.of(
                "opcode", 500101,
                "protocol_version", List.of("robot-ws"),
                "field_description_json", Map.of(
                        "outbound", List.of(row("deviceId", "string", true)),
                        "inboundSuccess", List.of(Map.of(
                                "path", "data.electricity",
                                "type", "string",
                                "label", "设备电量或电压",
                                "required", false
                        ))
                )
        ));
        EntityRpcProtocolInstructionCatalog catalog = catalogWith(dto);
        CatalogLookup lookup = catalog.findVolume(500101, null, ProtocolInstructionCatalog.VOLUME_INBOUND_SUCCESS);
        assertTrue(lookup.ok());
        assertEquals("设备电量或电压", lookup.rows().get(0).label());
        assertEquals("deviceId", catalog.findMainPacket(500101, null).rows().get(0).path());
    }

    @Test
    void sameOpcodeDifferentBooks_deviceVersionSelectsThatTopic() {
        EntityRpcProtocolInstructionCatalog catalog = catalogWith(
                entityWithTopic(500104, List.of("robot-ws"), "inspection_command_accepted",
                        List.of(row("taskId", "string", true))),
                entityWithTopic(500104, List.of("uav-ws"), "inspection_command_accepted",
                        List.of(row("taskId", "string", true), row("routeId", "string", false)))
        );
        CatalogLookup lookup = catalog.findMainPacket(500104, "robot-ws");
        assertTrue(lookup.ok());
        assertEquals("inspection_command_accepted", lookup.forwardTopic());
        assertEquals(1, lookup.rows().size());
    }

    @Test
    void versionNotOnAnyBook_exposesGap() {
        EntityRpcProtocolInstructionCatalog catalog = catalogWith(
                entity(200501, List.of("robot-ws"), List.of(row("opcode", "integer", true)))
        );
        assertEquals("找不到该协议版本的字段说明", catalog.findMainPacket(200501, "uav-ws").error());
    }

    @Test
    void requiredWhen_isReadFromTheFieldRow() {
        java.util.LinkedHashMap<String, Object> frequency = new java.util.LinkedHashMap<>();
        frequency.put("path", "frequency");
        frequency.put("type", "integer");
        frequency.put("label", "上报频率（秒）");
        frequency.put("required", false);
        frequency.put("requiredWhen", Map.of("path", "enable", "equals", true));
        EntityRpcProtocolInstructionCatalog catalog = catalogWith(
                entity(500102, List.of("uav-ws"), List.of(frequency)));
        CatalogLookup lookup = catalog.findVolume(500102, "uav-ws", ProtocolInstructionCatalog.VOLUME_OUTBOUND);
        assertTrue(lookup.ok());
        FieldDescriptionRow row = lookup.rows().get(0);
        assertEquals(false, row.required());
        assertEquals("enable", row.requiredWhen().path());
        assertEquals(Boolean.TRUE, row.requiredWhen().expected());
    }

    private static EntityRpcProtocolInstructionCatalog catalogWith(EntityRespDTO... entities) {
        EntityRpcApi api = mock(EntityRpcApi.class);
        when(api.listEntities(eq("data_protocol"), isNull()))
                .thenReturn(CommonResult.success(List.of(entities)));
        return new EntityRpcProtocolInstructionCatalog(api, new ObjectMapper());
    }

    private static EntityRespDTO entityWithTopic(
            int opcode,
            List<String> protocolVersions,
            String forwardTopic,
            List<Map<String, Object>> outbound
    ) {
        EntityRespDTO dto = entity(opcode, protocolVersions, outbound);
        Map<String, Object> fields = new java.util.LinkedHashMap<>(dto.getCustomFields());
        Map<String, Object> description = new java.util.LinkedHashMap<>();
        Object raw = fields.get("field_description_json");
        if (raw instanceof Map<?, ?> map) {
            map.forEach((key, value) -> description.put(String.valueOf(key), value));
        }
        description.put("forwardTopic", forwardTopic);
        fields.put("field_description_json", description);
        dto.setCustomFields(fields);
        return dto;
    }

    private static EntityRespDTO entity(int opcode, List<Map<String, Object>> outbound) {
        return entity(opcode, List.of(), outbound);
    }

    private static EntityRespDTO entity(
            int opcode,
            List<String> protocolVersions,
            List<Map<String, Object>> outbound
    ) {
        EntityRespDTO dto = new EntityRespDTO();
        dto.setCustomFields(Map.of(
                "opcode", opcode,
                "protocol_version", protocolVersions,
                "field_description_json", Map.of("outbound", outbound)
        ));
        return dto;
    }

    private static Map<String, Object> row(String path, String type, boolean required) {
        return Map.of("path", path, "type", type, "label", path, "required", required);
    }
}
