package cn.cheers.x.module.dynamicbusiness.service.quant;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.quant.QuantExternalSourceDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.quant.QuantExternalSourceMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

/**
 * 保存和列出量化选股的外部数据源。
 * 负责：按名称写入本租户的一行，令牌只在服务端保留。
 * 不管什么：不把令牌回给页面，不在打开页面时采集行情或财报。
 */
@Service
public class QuantExternalSourceService {

    @Resource
    private QuantExternalSourceMapper quantExternalSourceMapper;

    /** 本租户已有的数据源。每项只带已经配置过的令牌名称。 */
    public List<QuantExternalSourceDO> list() {
        return quantExternalSourceMapper.selectListOrderById();
    }

    /** 页面上能看到的令牌名称。 */
    public List<String> configuredSecretNames(QuantExternalSourceDO row) {
        return QuantExternalSourceSecrets.names(row.getSecrets());
    }

    /**
     * 保存一个数据源。
     * 名称相同则更新这一行。某项令牌留空则保留原值。
     */
    public void save(String name, boolean enabled, Map<String, String> secrets) {
        String sourceName = name == null ? "" : name.trim();
        if (!StringUtils.hasText(sourceName) || sourceName.length() > 64) {
            throw new ServiceException(400, "请填写数据源名称");
        }
        Map<String, String> incoming = secrets == null ? Map.of() : secrets;
        for (String slot : incoming.keySet()) {
            if (slot != null && slot.trim().length() > 32) {
                throw new ServiceException(400, "令牌名称过长");
            }
        }
        QuantExternalSourceDO existing = quantExternalSourceMapper.selectByName(sourceName);
        if (existing == null) {
            QuantExternalSourceDO created = new QuantExternalSourceDO();
            created.setName(sourceName);
            created.setEnabled(enabled);
            created.setSecrets(QuantExternalSourceSecrets.merge("{}", incoming));
            quantExternalSourceMapper.insert(created);
            return;
        }
        existing.setEnabled(enabled);
        existing.setSecrets(QuantExternalSourceSecrets.merge(existing.getSecrets(), incoming));
        quantExternalSourceMapper.updateById(existing);
    }

    /** 给以后的采集程序按名称取令牌。页面接口禁止调用。 */
    public Map<String, String> secretsForCollector(String name) {
        QuantExternalSourceDO row = quantExternalSourceMapper.selectByName(name);
        if (row == null || !Boolean.TRUE.equals(row.getEnabled())) {
            return Map.of();
        }
        return QuantExternalSourceSecrets.values(row.getSecrets());
    }
}
