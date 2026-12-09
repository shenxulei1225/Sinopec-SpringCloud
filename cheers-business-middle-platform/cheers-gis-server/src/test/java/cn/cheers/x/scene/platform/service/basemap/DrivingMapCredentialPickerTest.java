package cn.cheers.x.scene.platform.service.basemap;

import cn.cheers.x.gis.api.dto.DrivingMapCredentialDTO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DrivingMapCredentialPickerTest {

    @Test
    void baiduWinsWhenBothAreSaved() {
        DrivingMapCredentialDTO picked = DrivingMapCredentialPicker.pick(" baidu-key ", "amap-key");
        assertEquals("baidu", picked.getProviderCode());
        assertEquals("baidu-key", picked.getToken());
    }

    @Test
    void amapIsUsedOnlyWhenBaiduIsEmpty() {
        DrivingMapCredentialDTO picked = DrivingMapCredentialPicker.pick("  ", "amap-key");
        assertEquals("amap", picked.getProviderCode());
        assertEquals("amap-key", picked.getToken());
    }

    @Test
    void neitherSavedReturnsNull() {
        assertNull(DrivingMapCredentialPicker.pick(null, ""));
    }
}
