package cn.cheers.x.scene.platform.service.basemap;

import cn.cheers.x.gis.api.dto.DrivingMapCredentialDTO;
import cn.cheers.x.scene.platform.enums.GisProviderCodeEnum;
import org.springframework.util.StringUtils;

/**
 * 从 GIS 管理已保存的百度、高德密钥里选出这一次驾车用哪一个。
 * 已保存百度就用百度。只保存了高德才用高德。都没有就返回 null，不另造一份密钥。
 */
public final class DrivingMapCredentialPicker {

    private DrivingMapCredentialPicker() {
    }

    public static DrivingMapCredentialDTO pick(String baiduToken, String amapToken) {
        if (StringUtils.hasText(baiduToken)) {
            return credential(GisProviderCodeEnum.BAIDU.getCode(), baiduToken.trim());
        }
        if (StringUtils.hasText(amapToken)) {
            return credential(GisProviderCodeEnum.AMAP.getCode(), amapToken.trim());
        }
        return null;
    }

    private static DrivingMapCredentialDTO credential(String providerCode, String token) {
        DrivingMapCredentialDTO dto = new DrivingMapCredentialDTO();
        dto.setProviderCode(providerCode);
        dto.setToken(token);
        return dto;
    }
}
