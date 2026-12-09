package cn.cheers.x.emergency.command.service.driving;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.gis.api.GisProviderConnectionApi;
import cn.cheers.x.gis.api.dto.DrivingMapCredentialDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 向 GIS 服务读取当前客户的驾车密钥。
 *
 * 管什么：已保存百度就拿到百度，只保存了高德才拿到高德。
 * 不管什么：不在应急指挥服务里另存一份密钥。GIS 服务暂时没有响应时直接说明。
 * 禁止：把密钥写进日志。
 */
@Service
public class GisDrivingCredentialSource implements DrivingMapCredentialSource {

    @Resource
    private GisProviderConnectionApi gisProviderConnectionApi;

    @Override
    public DrivingMapCredential current() {
        DrivingMapCredentialDTO dto;
        try {
            dto = gisProviderConnectionApi.getDrivingCredential().getCheckedData();
        } catch (ServiceException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new ServiceException(502, "驾车路线暂时没有响应");
        }
        if (dto == null || !StringUtils.hasText(dto.getProviderCode()) || !StringUtils.hasText(dto.getToken())) {
            return null;
        }
        return new DrivingMapCredential(dto.getProviderCode().trim(), dto.getToken().trim());
    }
}
