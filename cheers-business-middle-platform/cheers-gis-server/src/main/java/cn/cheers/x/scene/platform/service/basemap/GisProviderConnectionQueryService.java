package cn.cheers.x.scene.platform.service.basemap;

import cn.cheers.x.gis.api.dto.DrivingMapCredentialDTO;
import cn.cheers.x.scene.platform.controller.admin.basemap.vo.GisProviderConnectionRespVO;

import java.util.List;

/**
 * 读当前客户的地图服务连接。只读，不写。没配置就如实返回没配置，不从环境变量或别处补令牌。
 */
public interface GisProviderConnectionQueryService {

    /**
     * 每种地图服务一行。顺序：天地图、Cesium、GeoServer、超图、ArcGIS、百度、高德。
     * 百度、高德的密钥正文只给能保存连接的人。其他人只看到是否已配置。
     */
    List<GisProviderConnectionRespVO> listConnections();

    /**
     * 驾车路线用的那一把密钥。已保存百度就返回百度，只保存了高德才返回高德。都没有时返回 null。
     */
    DrivingMapCredentialDTO drivingCredential();
}
