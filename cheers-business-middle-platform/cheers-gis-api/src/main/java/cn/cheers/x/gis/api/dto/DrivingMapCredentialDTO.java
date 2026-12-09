package cn.cheers.x.gis.api.dto;

import lombok.Data;

/**
 * 当前客户已保存的驾车密钥。只在 GIS 服务和应急指挥服务之间传递。
 * providerCode 为 baidu 或 amap。两种都保存了时，GIS 服务只返回百度。
 */
@Data
public class DrivingMapCredentialDTO {

    private String providerCode;
    private String token;
}
