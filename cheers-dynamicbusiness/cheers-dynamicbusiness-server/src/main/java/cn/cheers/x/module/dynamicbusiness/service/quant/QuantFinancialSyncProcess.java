package cn.cheers.x.module.dynamicbusiness.service.quant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 财报补数进程是否还在。
 * 负责：看补数程序写下的进程号和当前股票。
 * 不管什么：不启动进程，不读取令牌。
 */
final class QuantFinancialSyncProcess {

    static final Path PID_FILE = Path.of("/tmp/quant-financial-sync.pid");
    static final Path CURRENT_FILE = Path.of("/tmp/quant-financial-sync.json");

    private static final ObjectMapper JSON = new ObjectMapper();

    private QuantFinancialSyncProcess() {
    }

    static boolean alive() {
        long pid = pid();
        if (pid <= 0) {
            return false;
        }
        return ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false);
    }

    /** 补数程序正在请求的那一只。还没写到股票时返回空。 */
    static Stock currentStock() {
        if (!Files.isRegularFile(CURRENT_FILE)) {
            return null;
        }
        try {
            JsonNode node = JSON.readTree(CURRENT_FILE.toFile());
            String code = text(node, "code");
            String name = text(node, "name");
            if (code.isEmpty() && name.isEmpty()) {
                return null;
            }
            return new Stock(code, name);
        } catch (Exception ex) {
            return null;
        }
    }

    private static long pid() {
        if (!Files.isRegularFile(PID_FILE)) {
            return 0;
        }
        try {
            String text = Files.readString(PID_FILE).trim();
            return Long.parseLong(text);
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

    record Stock(String code, String name) {
    }
}
