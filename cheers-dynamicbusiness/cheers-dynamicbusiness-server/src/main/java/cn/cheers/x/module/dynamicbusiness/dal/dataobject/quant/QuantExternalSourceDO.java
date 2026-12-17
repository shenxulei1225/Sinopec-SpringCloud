package cn.cheers.x.module.dynamicbusiness.dal.dataobject.quant;

import cn.cheers.x.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 量化选股的一个外部数据源。
 * 权威是本表。令牌只在采集时由服务端读取。
 * 不管什么：不保存邮箱账号，不保存行情和财报。
 */
@TableName("quant_external_source")
@Data
@EqualsAndHashCode(callSuper = true)
public class QuantExternalSourceDO extends TenantBaseDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 数据源名称，例如腾讯、巨潮。同一租户内不重复。 */
    private String name;

    /** 停用后采集不再使用这一行。 */
    private Boolean enabled;

    /** 令牌原文。接口不把这一列返回给页面。 */
    private String secrets;
}
