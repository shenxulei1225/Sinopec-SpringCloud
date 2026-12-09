package cn.cheers.x.meeting.conference;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 钉钉会议的应用凭证。三项缺任一，创建直接拒绝，不编本地会议号。
 */
@Data
@Component
@ConfigurationProperties(prefix = "cheers.meeting.dingtalk")
public class DingTalkMeetingProperties {

    /** 钉钉应用 Key。空着表示还没配置。 */
    private String appKey = "";

    /** 钉钉应用密钥。空着表示还没配置。 */
    private String appSecret = "";

    /**
     * 会议发起人的 unionId。
     * 创建会议接口的 userId 要这个值，不是通讯录 userid，也不是企业 CorpId。
     */
    private String hostUserId = "";

    /** 钉钉开放接口地址。 */
    private String apiBase = "https://api.dingtalk.com";
}
