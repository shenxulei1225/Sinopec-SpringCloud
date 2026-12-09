package cn.cheers.x.scene.platform.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS 管理页「GIS 服务连接」里的地图服务。
 * 天地图、Cesium 只填浏览器令牌。GeoServer、超图、ArcGIS 填瓦片地址模板，令牌可选。
 * 百度、高德只填服务端密钥，给应急指挥的驾车路线用，不参与底图。
 * 底图编码与前端底图选项一致（tianditu / cesium-ion / geoserver / supermap / arcgis）。
 */
@Getter
@AllArgsConstructor
public enum GisProviderCodeEnum {

    TIANDITU("tianditu", "天地图", false, false),
    CESIUM_ION("cesium-ion", "Cesium", false, false),
    GEOSERVER("geoserver", "GeoServer", true, false),
    SUPERMAP("supermap", "超图", true, false),
    ARCGIS("arcgis", "ArcGIS", true, false),
    BAIDU("baidu", "百度", false, true),
    AMAP("amap", "高德", false, true);

    /** 前后端共用的服务编码 */
    private final String code;
    /** 没填显示名时界面用的名字 */
    private final String defaultLabel;
    /** true：按瓦片地址模板转发（本地化部署的服务） */
    private final boolean tileTemplate;
    /**
     * true：服务端密钥。驾车路线由后台读取。
     * 没有「保存地图服务连接」权限的人，列表里只看到是否已配置，看不到密钥正文。
     */
    private final boolean serverCredential;

    /** 按编码找服务。编码不认识时返回 null，由调用方报错。 */
    public static GisProviderCodeEnum of(String code) {
        for (GisProviderCodeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
