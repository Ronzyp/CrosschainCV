package com.demo.relayer.util;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class RowValueUtils {

    private RowValueUtils() {
    }

    public static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    public static int asInt(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Boolean bool) {
            return bool ? 1 : 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        String text = String.valueOf(value).trim();
        if ("true".equalsIgnoreCase(text)) {
            return 1;
        }
        if ("false".equalsIgnoreCase(text)) {
            return 0;
        }
        return Integer.parseInt(text);
    }

    public static long asLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Boolean bool) {
            return bool ? 1L : 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        String text = String.valueOf(value).trim();
        if ("true".equalsIgnoreCase(text)) {
            return 1L;
        }
        if ("false".equalsIgnoreCase(text)) {
            return 0L;
        }
        return Long.parseLong(text);
    }

    public static double asDouble(Object value) {
        if (value == null) {
            return 0D;
        }
        if (value instanceof Number number) {
            return new BigDecimal(String.valueOf(number)).doubleValue();
        }
        return Double.parseDouble(String.valueOf(value));
    }

    public static List<String> splitCommaValues(Object value) {
        if (value == null) {
            return Collections.emptyList();
        }
        return Arrays.stream(String.valueOf(value).split(","))
                .map(String::trim)
                .filter(Objects::nonNull)
                .filter(item -> !item.isEmpty())
                .toList();
    }
}
