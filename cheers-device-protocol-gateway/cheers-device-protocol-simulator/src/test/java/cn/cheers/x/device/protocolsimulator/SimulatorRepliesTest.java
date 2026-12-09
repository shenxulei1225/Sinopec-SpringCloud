package cn.cheers.x.device.protocolsimulator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulatorRepliesTest {

    private static final String PHOTO_URL = "http://127.0.0.1:8303/simulator/sample-photo.jpg";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SimulatorState state = new SimulatorState();
    private final SimulatorReplies replies = new SimulatorReplies(
            objectMapper, state, "dev-1", "uav", PHOTO_URL);

    @Test
    void timedStatus_writesOperatePointAndCurrentPosition() throws Exception {
        JsonNode root = objectMapper.readTree(replies.timedStatus("dev-1", 2, 1_624_511_261_000L));

        assertEquals(500103, root.path("opcode").asInt());
        assertEquals("dev-1", root.path("deviceId").asText());
        JsonNode pack = root.path("result");
        assertEquals(200501, pack.path("opcode").asInt());
        assertEquals(2, pack.path("sequence").asInt());
        assertEquals("222222", pack.path("reportPoint").path("pointId").asText());
        JsonNode body = pack.path("result");
        assertEquals("222222", body.path("operatePoint").path("pointId").asText());
        assertEquals("31.0383416830", body.path("operatePoint").path("lat").asText());
        assertEquals(1_624_511_261L, body.path("operatePoint").path("optime").asLong());
        assertEquals("80", body.path("operatePoint").path("electric").asText());
        assertEquals(2, body.path("sequence").asInt());
        assertEquals(1_624_511_261L, body.path("time").asLong());
        assertTrue(body.path("fault").isMissingNode());
        assertTrue(body.path("faultReason").isMissingNode());
        assertEquals(1, body.path("dataLink").asInt());
        assertEquals("31.0383416830", body.path("lat").asText());
        assertEquals("17.874", body.path("height").asText());
    }

    @Test
    void locate_repliesAckThenSameOpcode() throws Exception {
        List<String> sent = replies.immediate(
                "{\"opcode\":500101,\"msgId\":\"m1\",\"deviceId\":\"dev-1\"}", 1000L);

        assertEquals(500106, objectMapper.readTree(sent.get(0)).path("opcode").asInt());
        JsonNode body = objectMapper.readTree(sent.get(1));
        assertEquals(500101, body.path("opcode").asInt());
        assertEquals(200, body.path("code").asInt());
        assertEquals("dev-1", body.path("data").path("deviceId").asText());
        assertEquals("17.874", body.path("data").path("height").asText());
        assertTrue(body.path("data").path("fault").isMissingNode());
        assertTrue(body.path("data").path("faultReasion").isMissingNode());
        assertEquals(1, body.path("data").path("dataLink").asInt());
    }

    @Test
    void stepResult_staysOnResultLikeOldSimulator() throws Exception {
        replies.immediate(
                "{\"opcode\":500104,\"msgId\":\"m2\",\"templateId\":\"t1\",\"packages\":\"[{\\\"opcode\\\":200102,\\\"sequence\\\":0,\\\"request\\\":{\\\"pointId\\\":\\\"p1\\\"}}]\"}",
                2000L);

        List<String> steps = replies.runTask("task-1", state.packet("t1").orElseThrow().packagesJson(), 3000L);
        JsonNode step = objectMapper.readTree(steps.get(1));
        assertEquals(500202, step.path("opcode").asInt());
        assertEquals(200102, step.path("result").path("opcode").asInt());
        assertEquals(0, step.path("result").path("sequence").asInt());
        assertTrue(step.path("packages").isMissingNode());
    }

    @Test
    void robot_stepResult_usesPackagesAndEchoesHeartbeat() throws Exception {
        SimulatorState robotState = new SimulatorState();
        SimulatorReplies robot = new SimulatorReplies(
                objectMapper, robotState, "robot-sim-001", "robot", PHOTO_URL);
        robot.immediate(
                "{\"opcode\":500104,\"msgId\":\"m2\",\"templateId\":\"t1\",\"packages\":\"[{\\\"opcode\\\":200301,\\\"sequence\\\":1,\\\"request\\\":{\\\"pointId\\\":\\\"p1\\\"}}]\"}",
                2000L);

        List<String> steps = robot.runTask("task-1", robotState.packet("t1").orElseThrow().packagesJson(), 3000L);
        JsonNode started = objectMapper.readTree(steps.get(0));
        assertEquals(500203, started.path("opcode").asInt());
        assertEquals("task-1", started.path("taskId").asText());
        assertEquals("3000", started.path("msgId").asText());
        assertEquals("39.1277217676", started.path("reportPoint").path("lat").asText());
        assertEquals("222222", started.path("reportPoint").path("pointId").asText());
        assertEquals(3, started.path("reportPoint").path("reportTime").asInt());
        JsonNode step = objectMapper.readTree(steps.get(1));
        assertEquals(500202, step.path("opcode").asInt());
        assertEquals("task-1", step.path("taskId").asText());
        assertEquals(200301, step.path("packages").path("opcode").asInt());
        assertEquals(1, step.path("packages").path("sequence").asInt());
        assertEquals(222222, step.path("packages").path("reportPoint").path("pointId").asInt());
        assertEquals(PHOTO_URL, step.path("packages").path("result").path("photos").get(0).path("data").asText());
        assertTrue(step.path("result").isMissingNode());

        List<String> heartbeat = robot.immediate("{\"opcode\":500105,\"msgId\":\"hb\"}", 4000L);
        assertEquals(1, heartbeat.size());
        assertEquals(500105, objectMapper.readTree(heartbeat.get(0)).path("opcode").asInt());

        JsonNode ownBeat = objectMapper.readTree(robot.heartbeat(4_000L));
        assertEquals(500105, ownBeat.path("opcode").asInt());
        assertEquals("hb-4", ownBeat.path("msgId").asText());
        assertEquals(4L, ownBeat.path("time").asLong());
        assertNull(replies.heartbeat(4_000L));
    }

    @Test
    void stepWithoutSequence_isNotReported() throws Exception {
        replies.immediate(
                "{\"opcode\":500104,\"msgId\":\"m7\",\"templateId\":\"t2\",\"packages\":\"[{\\\"opcode\\\":200102,\\\"request\\\":{}}]\"}",
                6000L);

        List<String> steps = replies.runTask("task-2", state.packet("t2").orElseThrow().packagesJson(), 6001L);

        assertEquals(2, steps.size());
        assertEquals(500203, objectMapper.readTree(steps.get(0)).path("opcode").asInt());
        assertEquals("task-2", objectMapper.readTree(steps.get(0)).path("taskId").asText());
        assertEquals(500203, objectMapper.readTree(steps.get(1)).path("opcode").asInt());
    }

    @Test
    void listTemplates_returnsSavedRowsAndUnknownOpcodeIsNotSuccess() throws Exception {
        replies.immediate(
                "{\"opcode\":500104,\"msgId\":\"m3\",\"templateId\":\"100111\",\"packages\":\"[]\"}",
                5000L);

        JsonNode listed = objectMapper.readTree(replies.immediate(
                "{\"opcode\":500303,\"msgId\":\"m4\"}", 5001L).get(1));
        assertEquals(200, listed.path("code").asInt());
        assertEquals("100111", listed.path("data").path("templates").get(0).path("templateId").asText());
        assertEquals("5000", listed.path("data").path("templates").get(0).path("lineId").asText());

        JsonNode empty = objectMapper.readTree(new SimulatorReplies(
                objectMapper, new SimulatorState(), "dev-1", "robot", PHOTO_URL)
                .immediate("{\"opcode\":500303,\"msgId\":\"m5\"}", 5002L).get(1));
        assertEquals(0, empty.path("data").path("templates").size());

        JsonNode unknown = objectMapper.readTree(replies.immediate(
                "{\"opcode\":509999,\"msgId\":\"m6\"}", 5003L).get(1));
        assertEquals(900103, unknown.path("code").asInt());
    }

    @Test
    void readPacket_blankPackages_isEmptyList() throws Exception {
        state.savePacket("t-empty", "line-1", "");

        JsonNode body = objectMapper.readTree(replies.immediate(
                "{\"opcode\":500301,\"msgId\":\"m9\",\"templateId\":\"t-empty\"}", 4000L).get(1));

        assertEquals(200, body.path("code").asInt());
        assertTrue(body.path("data").path("packages").isArray());
        assertEquals(0, body.path("data").path("packages").size());
    }
}
