package cn.cheers.x.system.dal.dataobject.notify;

import cn.cheers.x.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 一个业务的一种通知方式。
 * 权威是 system_notice_route。调用方不在这里改配置。
 * 不管发送本身。没有这一行时，发送处不得另选一种方式。
 */
@TableName("system_notice_route")
@KeySequence("system_notice_route_id_seq")
@Data
@EqualsAndHashCode(callSuper = true)
public class NoticeRouteDO extends TenantBaseDO {

    @TableId
    private Long id;

    /** 业务通知编码。 */
    private String noticeCode;

    /** 通知方式：inbox 站内信，mail 邮件，sms 短信。 */
    private String channel;

    /** 这一方式使用的模板编码。 */
    private String templateCode;

    /** 0 开启，1 停用。 */
    private Integer status;

    private String remark;
}
