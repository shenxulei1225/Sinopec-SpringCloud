package cn.cheers.x.meeting.conference;

import cn.cheers.x.framework.common.exception.ServiceException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * 向钉钉会议创建一场视频会议。
 *
 * 管什么：用已配置的应用凭证换访问令牌，再创建会议，读出接入号和入会链接。
 * 不管什么：不决定参会人，不发通知，不在凭证缺失时编一个会议号。
 */
@Component
public class DingTalkVideoConferenceClient {

    private final DingTalkMeetingProperties properties;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public DingTalkVideoConferenceClient(DingTalkMeetingProperties properties) {
        this.properties = properties;
    }

    /**
     * 创建一场钉钉会议。凭证没配齐时拒绝。钉钉没返回接入号或链接时拒绝。
     */
    public CreatedConference create(String title) {
        if (!StringUtils.hasText(properties.getAppKey())
                || !StringUtils.hasText(properties.getAppSecret())
                || !StringUtils.hasText(properties.getHostUserId())) {
            throw new ServiceException(400, "钉钉会议还没有配置应用凭证");
        }
        String token = accessToken();
        JSONObject body = new JSONObject();
        // 钉钉这里的 userId 是发起人 unionId，配置里存的就是这个值。
        body.put("userId", properties.getHostUserId().trim());
        body.put("confTitle", title);
        body.put("inviteCaller", false);
        String response = post("/v1.0/conference/videoConferences", body.toJSONString(), token);
        return readConference(response);
    }

    /** 钉钉创建会议的响应。接入号或入会链接空着就拒绝。 */
    static CreatedConference readConference(String body) {
        JSONObject json = JSON.parseObject(body);
        if (json == null) {
            throw new ServiceException(400, "钉钉没有返回接入号或入会链接");
        }
        String accessNumber = text(json.get("conferenceId"));
        String joinLink = text(json.get("externalLinkUrl"));
        if (accessNumber.isEmpty() || joinLink.isEmpty()) {
            throw new ServiceException(400, "钉钉没有返回接入号或入会链接");
        }
        String password = text(json.get("conferencePassword"));
        return new CreatedConference(accessNumber, joinLink, password.isEmpty() ? null : password);
    }

    private String accessToken() {
        JSONObject body = new JSONObject();
        body.put("appKey", properties.getAppKey().trim());
        body.put("appSecret", properties.getAppSecret().trim());
        JSONObject json = JSON.parseObject(post("/v1.0/oauth2/accessToken", body.toJSONString(), null));
        String token = json == null ? "" : text(json.get("accessToken"));
        if (token.isEmpty()) {
            throw new ServiceException(400, "钉钉会议没有建成：没有拿到访问令牌");
        }
        return token;
    }

    private String post(String path, String body, String token) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(properties.getApiBase() + path))
                .timeout(Duration.ofSeconds(12))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            request.header("x-acs-dingtalk-access-token", token);
        }
        try {
            HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new ServiceException(400, "钉钉会议没有建成：" + errorMessage(response.body()));
            }
            return response.body();
        } catch (ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ServiceException(400, "钉钉会议没有建成");
        }
    }

    private static String errorMessage(String body) {
        JSONObject json = JSON.parseObject(body);
        String message = json == null ? "" : text(json.get("message"));
        return message.isEmpty() ? "钉钉没有返回原因" : message;
    }

    private static String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    /** 钉钉返回的一场会议。接入号和入会链接都有值。 */
    public record CreatedConference(String accessNumber, String joinLink, String password) {
    }
}
