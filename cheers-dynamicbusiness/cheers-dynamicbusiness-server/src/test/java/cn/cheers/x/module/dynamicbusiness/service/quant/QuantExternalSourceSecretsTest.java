package cn.cheers.x.module.dynamicbusiness.service.quant;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuantExternalSourceSecretsTest {

    @Test
    void blankInputKeepsTheStoredTokenAndNamesHideTheValue() {
        Map<String, String> incoming = new LinkedHashMap<>();
        incoming.put("访问键", "");
        incoming.put("访问密钥", "new-secret");
        String stored = QuantExternalSourceSecrets.merge("{\"访问键\":\"old-key\"}", incoming);
        assertEquals(java.util.List.of("访问键", "访问密钥"), QuantExternalSourceSecrets.names(stored));
        assertEquals("old-key", QuantExternalSourceSecrets.values(stored).get("访问键"));
        assertEquals("new-secret", QuantExternalSourceSecrets.values(stored).get("访问密钥"));
    }
}
