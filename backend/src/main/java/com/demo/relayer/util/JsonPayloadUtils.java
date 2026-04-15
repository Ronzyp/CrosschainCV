package com.demo.relayer.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.Map;

public final class JsonPayloadUtils {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private JsonPayloadUtils() {
    }

    public static Object parseObject(Object raw) {
        if (raw == null) {
            return null;
        }
        String text = String.valueOf(raw);
        if (text.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(text, Object.class);
        } catch (Exception ignore) {
            return text;
        }
    }

    public static Map<String, Object> parseMap(Object raw) {
        if (raw == null) {
            return Collections.emptyMap();
        }
        String text = String.valueOf(raw);
        if (text.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return OBJECT_MAPPER.readValue(text, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ignore) {
            return Collections.emptyMap();
        }
    }
}
