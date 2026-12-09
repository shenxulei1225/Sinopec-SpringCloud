package cn.cheers.x.module.dynamicbusiness.service.operation;

import org.junit.jupiter.api.Test;
import org.postgresql.util.PGobject;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class StoredRecordReaderTest {

    @Test
    void customFieldStateStaysVisibleWithoutCoveringAColumn() throws Exception {
        PGobject bag = new PGobject();
        bag.setType("jsonb");
        bag.setValue("{\"event_status\":\"响应中\",\"longitude\":1}");
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("longitude", new BigDecimal("118.72"));
        row.put("custom_fields", bag);

        StoredRecordReader.overlayCustomFields(row);

        assertEquals("响应中", row.get("event_status"));
        assertEquals(new BigDecimal("118.72"), row.get("longitude"));
    }

    @Test
    void nonObjectBagDoesNotInventKeys() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("custom_fields", "不是对象");

        StoredRecordReader.overlayCustomFields(row);

        assertFalse(row.containsKey("event_status"));
    }
}
