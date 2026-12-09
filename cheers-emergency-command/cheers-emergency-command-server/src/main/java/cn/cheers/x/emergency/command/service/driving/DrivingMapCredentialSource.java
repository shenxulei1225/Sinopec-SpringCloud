package cn.cheers.x.emergency.command.service.driving;

/**
 * 读取 GIS 管理里已保存的驾车密钥。
 * 没有保存时返回 null。调用方提示还没有配置，不改用直线，也不读环境变量。
 */
public interface DrivingMapCredentialSource {

    DrivingMapCredential current();
}
