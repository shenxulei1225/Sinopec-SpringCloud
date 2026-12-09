package cn.cheers.x.emergency.command.service.driving;

/**
 * GIS 管理里已经保存的那一把驾车密钥。
 *
 * @param providerCode baidu 或 amap
 * @param token 服务端密钥。页面不拿这把密钥去请求地图
 */
public record DrivingMapCredential(String providerCode, String token) {
}
