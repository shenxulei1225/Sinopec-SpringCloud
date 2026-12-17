package cn.cheers.x.module.dynamicbusiness.service.quant;

import cn.cheers.x.framework.common.exception.ServiceException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * 行情中心点「同步数据」后拉起财报补数。
 * 负责：财报或总市值和行业停住时各启动一次。巨潮令牌只从已保存的数据源读，不写进日志。
 * 不管什么：不补日线。打开行情中心不调用。
 * 禁止：同一项还在跑时再开一遍。
 */
@Service
@RequiredArgsConstructor
public class QuantFinancialSyncLauncher {

    private static final Path SCRIPT = Path.of("/tmp/sync_financial_reports.py");
    private static final Path LOG = Path.of("/tmp/financial_report.log");
    private static final Path PROFILE_SCRIPT = Path.of("/tmp/sync_tencent_profile.py");
    private static final Path PROFILE_LOG = Path.of("/tmp/tencent_profile.log");

    private final QuantExternalSourceService quantExternalSourceService;
    private final Object startLock = new Object();

    /** 财报和总市值行业各自只在停住时拉起。已经在跑的那一项不再开一遍。 */
    public void startIfStopped() {
        synchronized (startLock) {
            startFinancial();
            startProfile();
        }
    }

    private void startFinancial() {
        if (QuantFinancialSyncProcess.alive()) {
            return;
        }
        Map<String, String> secrets = quantExternalSourceService.secretsForCollector("巨潮");
        String key = secrets.get("访问键");
        String secret = secrets.get("访问密钥");
        if (!StringUtils.hasText(key) || !StringUtils.hasText(secret)) {
            throw new ServiceException(400, "巨潮数据源还没有访问键和访问密钥");
        }
        if (!Files.isRegularFile(SCRIPT)) {
            throw new ServiceException(500, "财报补数程序不在");
        }
        ProcessBuilder builder = new ProcessBuilder("/usr/bin/setsid", "python3", SCRIPT.toString());
        builder.redirectErrorStream(true);
        builder.redirectOutput(ProcessBuilder.Redirect.appendTo(LOG.toFile()));
        builder.redirectInput(ProcessBuilder.Redirect.from(new File("/dev/null")));
        builder.environment().put("CNINFO_KEY", key);
        builder.environment().put("CNINFO_SECRET", secret);
        try {
            builder.start();
        } catch (Exception ex) {
            throw new ServiceException(500, "财报补数没有启动");
        }
        waitUntil(QuantFinancialSyncProcess::alive);
    }

    /** 只补还没有总市值或行业的股票。腾讯公开行情，不使用巨潮令牌。 */
    private void startProfile() {
        if (QuantProfileSyncProcess.alive()) {
            return;
        }
        if (!Files.isRegularFile(PROFILE_SCRIPT)) {
            throw new ServiceException(500, "总市值和行业补数程序不在");
        }
        try {
            launch(PROFILE_SCRIPT, PROFILE_LOG);
        } catch (Exception ex) {
            throw new ServiceException(500, "总市值和行业补数没有启动");
        }
        waitUntil(QuantProfileSyncProcess::alive);
    }

    private void launch(Path script, Path log) throws Exception {
        ProcessBuilder builder = new ProcessBuilder("/usr/bin/setsid", "python3", script.toString());
        builder.redirectErrorStream(true);
        builder.redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile()));
        builder.redirectInput(ProcessBuilder.Redirect.from(new File("/dev/null")));
        builder.start();
    }

    private void waitUntil(java.util.function.BooleanSupplier running) {
        for (int i = 0; i < 30; i++) {
            if (running.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new ServiceException(500, "补数没有启动");
            }
        }
        throw new ServiceException(500, "补数没有启动");
    }
}
