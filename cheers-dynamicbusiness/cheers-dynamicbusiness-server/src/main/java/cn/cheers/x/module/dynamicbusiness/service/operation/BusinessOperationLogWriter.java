package cn.cheers.x.module.dynamicbusiness.service.operation;

import cn.cheers.x.framework.security.core.util.SecurityFrameworkUtils;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.module.dynamicbusiness.api.directory.dto.UserAccountDTO;
import cn.cheers.x.module.dynamicbusiness.service.directory.UserAccountDirectoryQueryService;
import jakarta.annotation.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 写业务操作记录：记录详情里「进度」看到的每一行。
 *
 * 管什么：按业务操作的句子模板，在操作真正做完时追加一行，记下操作人。
 * 不管什么：状态和字段的修改；读记录（见 BusinessOperationQueryService）。
 * 禁止：补写没有发生的步骤；模板为空时编一句。
 */
@Component
public class BusinessOperationLogWriter {

    /** 句子里的 {操作人} 换成当前登录人在人员目录里的名字。 */
    static final String OPERATOR = "操作人";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^{}]+)}");
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Resource
    private JdbcTemplate jdbcTemplate;
    @Resource
    private UserAccountDirectoryQueryService userAccountDirectoryQueryService;

    /** 模板为空表示这个操作不留记录，直接返回。 */
    public void appendFromTemplate(String entityTypeCode, Long entityId, String operationCode, String toState,
                                   String template, Map<String, Object> inputs) {
        if (!StringUtils.hasText(template)) {
            return;
        }
        append(entityTypeCode, entityId, operationCode, toState, render(template, inputs));
    }

    /**
     * 直接写一句。只给还没迁到业务操作的服务用（工单），它们自己拼好句子。
     * 迁到业务操作之后改用模板，这个入口随之删除。
     */
    public void append(String entityTypeCode, Long entityId, String operationCode, String toState, String sentence) {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        String actor = userId == null ? "" : String.valueOf(userId);
        jdbcTemplate.update(
                """
                        INSERT INTO dynamicbusiness.dynamic_operation_log
                            (entity_type_code, entity_id, operation_code, occurred_at, sentence, to_state,
                             operator_user_id, creator, updater, tenant_id)
                        VALUES (?,?,?,?,?,?,?,?,?,?)
                        """,
                entityTypeCode, entityId, operationCode, Timestamp.valueOf(LocalDateTime.now()), sentence,
                toState == null ? "" : toState, userId, actor, actor, TenantContextHolder.getRequiredTenantId());
    }

    /** {操作人} 换成登录人名字；{编码} 换成提交的输入，时间只留到分钟；没有的输入换成空。 */
    String render(String template, Map<String, Object> inputs) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1).trim();
            String value = OPERATOR.equals(key) ? currentUserName() : text(inputs == null ? null : inputs.get(key));
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return out.toString().trim();
    }

    private String currentUserName() {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null || userId <= 0) {
            return "";
        }
        UserAccountDTO user = userAccountDirectoryQueryService.getUserAccount(userId);
        return user == null || !StringUtils.hasText(user.getNickname()) ? "" : user.getNickname().trim();
    }

    private static String text(Object value) {
        if (value == null) {
            return "";
        }
        String raw = String.valueOf(value).trim();
        String normalized = raw.replace('T', ' ');
        if (normalized.length() == 19) {
            try {
                return MINUTE.format(LocalDateTime.parse(normalized, FULL));
            } catch (DateTimeParseException ignored) {
                // 不是时间就按原文写。
            }
        }
        return raw;
    }
}
