package cn.cheers.x.meeting.enums;

import cn.cheers.x.framework.common.enums.RpcConstants;

/**
 * 会议服务名。与 spring.application.name 保持一致。
 */
public final class ApiConstants {

    public static final String NAME = "meeting-server";

    public static final String PREFIX = RpcConstants.RPC_API_PREFIX + "/meeting";

    private ApiConstants() {
    }
}
