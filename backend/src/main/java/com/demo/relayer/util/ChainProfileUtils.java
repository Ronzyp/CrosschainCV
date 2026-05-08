package com.demo.relayer.util;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChainProfileUtils {

    private static final Pattern LOCAL_ENDPOINT_PATTERN = Pattern.compile("(https?://)?(127\\.0\\.0\\.1|localhost):(\\d{2,5})");
    private static final List<String> PRIORITY_ENDPOINT_KEYS = List.of(
            "url",
            "rpcUrl",
            "rpc_url",
            "nodeUrl",
            "node_url",
            "jsonRpcUrl",
            "json_rpc_url",
            "executionRpcUrl",
            "execution_rpc_url",
            "beaconApiUrl",
            "beacon_api_url",
            "endpoint",
            "host"
    );

    private ChainProfileUtils() {
    }

    public static String normalizeProduct(String... values) {
        for (String value : values) {
            String normalized = normalizeSingle(value);
            if (normalized != null) {
                return normalized;
            }
        }
        return "unknown";
    }

    public static String resolveSubtype(String normalizedProduct) {
        return switch (normalizedProduct) {
            case "fisco-bcos", "chainmaker", "antchain", "hyperchain", "cita", "xuperchain" -> "consortiumChain";
            default -> "publicChain";
        };
    }

    public static String displayProductName(String normalizedProduct) {
        return switch (normalizedProduct) {
            case "ethereum2", "ethereum" -> "以太坊链";
            case "dioxide" -> "Dioxide 链";
            case "fisco-bcos" -> "FISCO BCOS 联盟链";
            case "chainmaker" -> "长安链";
            case "antchain" -> "蚂蚁链";
            case "hyperchain" -> "趣链";
            case "cita" -> "溪塔链";
            case "polygon" -> "Polygon 链";
            case "eosio" -> "EOSIO 链";
            case "xuperchain" -> "百度超级链";
            default -> "其他区块链";
        };
    }

    public static String buildChainLabel(String normalizedProduct, int index) {
        String baseName = displayProductName(normalizedProduct);
        return baseName + " " + (char) ('A' + Math.max(index, 0));
    }

    public static String extractEndpoint(String rawProperties) {
        if (rawProperties == null || rawProperties.isBlank()) {
            return null;
        }
        String normalized = normalizeText(rawProperties);
        String fromObject = extractEndpointFromObject(JsonPayloadUtils.parseObject(normalized), new HashSet<>());
        if (fromObject != null) {
            return fromObject;
        }
        return extractEndpointFromText(normalized);
    }

    private static String extractEndpointFromObject(Object raw, Set<String> visitedTexts) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Map<?, ?> map) {
            for (String key : PRIORITY_ENDPOINT_KEYS) {
                Object candidate = map.get(key);
                String endpoint = extractEndpointFromObject(candidate, visitedTexts);
                if (endpoint != null) {
                    return endpoint;
                }
            }
            for (Object value : map.values()) {
                String endpoint = extractEndpointFromObject(value, visitedTexts);
                if (endpoint != null) {
                    return endpoint;
                }
            }
            return null;
        }
        if (raw instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                String endpoint = extractEndpointFromObject(item, visitedTexts);
                if (endpoint != null) {
                    return endpoint;
                }
            }
            return null;
        }
        String text = normalizeText(String.valueOf(raw));
        if (text.isBlank() || !visitedTexts.add(text)) {
            return null;
        }
        String directEndpoint = extractEndpointFromText(text);
        if (directEndpoint != null) {
            return directEndpoint;
        }
        if (looksLikeJson(text)) {
            String nestedEndpoint = extractEndpointFromObject(JsonPayloadUtils.parseObject(text), visitedTexts);
            if (nestedEndpoint != null) {
                return nestedEndpoint;
            }
        }
        if (looksLikeBase64(text)) {
            try {
                String decoded = normalizeText(new String(Base64.getDecoder().decode(text), StandardCharsets.UTF_8));
                String decodedEndpoint = extractEndpointFromObject(decoded, visitedTexts);
                if (decodedEndpoint != null) {
                    return decodedEndpoint;
                }
            } catch (IllegalArgumentException ignore) {
                return null;
            }
        }
        return null;
    }

    private static String extractEndpointFromText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        Matcher matcher = LOCAL_ENDPOINT_PATTERN.matcher(value);
        if (matcher.find()) {
            return "127.0.0.1:" + matcher.group(3);
        }
        return null;
    }

    private static boolean looksLikeJson(String text) {
        return text.startsWith("{") || text.startsWith("[");
    }

    private static boolean looksLikeBase64(String text) {
        if (text.length() < 24 || (text.length() % 4) != 0) {
            return false;
        }
        return text.matches("^[A-Za-z0-9+/=]+$");
    }

    private static String normalizeText(String value) {
        return value == null
                ? ""
                : value.replace("\\\"", "\"")
                .replace("\\/", "/")
                .replace("\n", "")
                .trim();
    }

    public static boolean isConsortiumChain(String subtype) {
        return "consortiumChain".equalsIgnoreCase(subtype);
    }

    private static String normalizeSingle(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String keyword = value.trim().toLowerCase(Locale.ROOT);
        if (keyword.contains("ethereum2") || keyword.contains("ethereum") || keyword.contains("geth") || keyword.contains("nimbus")) {
            return "ethereum2";
        }
        if (keyword.contains("dioxide")) {
            return "dioxide";
        }
        if (keyword.contains("fisco") || keyword.contains("bcos")) {
            return "fisco-bcos";
        }
        if (keyword.contains("chainmaker") || keyword.contains("长安")) {
            return "chainmaker";
        }
        if (keyword.contains("antchain") || keyword.contains("蚂蚁")) {
            return "antchain";
        }
        if (keyword.contains("hyperchain") || keyword.contains("趣链")) {
            return "hyperchain";
        }
        if (keyword.contains("cita") || keyword.contains("溪塔")) {
            return "cita";
        }
        if (keyword.contains("polygon") || keyword.contains("matic")) {
            return "polygon";
        }
        if (keyword.contains("eosio") || keyword.contains("eos")) {
            return "eosio";
        }
        if (keyword.contains("xuperchain") || keyword.contains("超级链")) {
            return "xuperchain";
        }
        return keyword;
    }

    public static Map<String, Integer> countBySubtype(Iterable<String> subtypes) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("publicChain", 0);
        counts.put("consortiumChain", 0);
        for (String subtype : subtypes) {
            String key = isConsortiumChain(subtype) ? "consortiumChain" : "publicChain";
            counts.put(key, counts.getOrDefault(key, 0) + 1);
        }
        return counts;
    }
}
