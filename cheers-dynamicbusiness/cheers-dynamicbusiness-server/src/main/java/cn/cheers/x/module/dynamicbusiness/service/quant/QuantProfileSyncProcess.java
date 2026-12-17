package cn.cheers.x.module.dynamicbusiness.service.quant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 总市值和行业补数进程是否还在。
 * 负责：看补数程序写下的进程号、当前股票和已补数量。
 * 不管什么：不启动进程。
 */
final class QuantProfileSyncProcess {

    static final Path PID_FILE = Path.of("/tmp/quant-profile-sync.pid");
    static final Path CURRENT_FILE = Path.of("/tmp/quant-profile-sync.json");

    private static final ObjectMapper JSON = new ObjectMapper();

    private QuantProfileSyncProcess() {
    }

    static boolean alive() {
        long pid = pid();
        if (pid <= 0) {
            return false;
        }
        return ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false);
    }

    /** 还没写到进度文件时返回空。 */
    static Progress progress() {
        if (!Files.isRegularFile(CURRENT_FILE)) {
            return null;
        }
        try {
            JsonNode node = JSON.readTree(CURRENT_FILE.toFile());
            return new Progress(text(node, "code"), text(node, "name"), number(node, "done"), number(node, "total"));
        } catch (Exception ex) {
            return null;
        }
    }

    private static long pid() {
        if (!Files.isRegularFile(PID_FILE)) {
            return 0;
        }
        try {
            return Long.parseLong(Files.readString(PID_FILE).trim());
        } catch (Exception ex) {
            return 0;
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return "";
        }
        return value.asText("").trim();
    }

    private static int number(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || !value.isNumber() ? 0 : value.asInt();
    }

    record Progress(String code, String name, int done, int total) {
    }
}
