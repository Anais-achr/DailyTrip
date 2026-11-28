package com.uge.dailytrip.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiServiceJsonCleanerTest {

    @Test
    void cleanJsonListExtractsFirstArray() {
        String raw = "intro\n[ {\"name\":\"A\"}, {\"name\":\"B\"} ]\nthanks";
        String result = AiService.cleanJsonList(raw);
        assertEquals("[ {\"name\":\"A\"}, {\"name\":\"B\"} ]", result);
    }

    @Test
    void cleanJsonClassicExtractsFirstObject() {
        String raw = "foo {\"id\":1} bar {\"id\":2}";
        assertEquals("{\"id\":1}", AiService.cleanJsonClassic(raw));
    }

    @Test
    void cleanersRejectNullInput() {
        assertThrows(NullPointerException.class, () -> AiService.cleanJsonList(null));
        assertThrows(NullPointerException.class, () -> AiService.cleanJsonClassic(null));
    }
}


