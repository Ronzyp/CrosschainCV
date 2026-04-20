package com.demo.relayer.service.impl;

import com.demo.relayer.mapper.AnalyticsMapper;
import com.demo.relayer.mapper.OverviewMapper;
import com.demo.relayer.model.dto.HeatmapQueryDTO;
import com.demo.relayer.model.vo.HeatmapVO;
import com.demo.relayer.service.AnalyticsService;
import com.demo.relayer.util.ChainProfileUtils;
import com.demo.relayer.util.RowValueUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final List<String> BASELINE_DOMAINS = List.of("testdomain1", "testdomain2");
    private static final Set<String> FIRST_PHYSICAL_CHAIN_IDS = Set.of("eth01.id", "eth02.id", "eth05.id", "eth06.id");
    private static final Set<String> SECOND_PHYSICAL_CHAIN_IDS = Set.of("eth04.id", "eth07.id");
    private static final Set<String> FIRST_PHYSICAL_DOMAINS = Set.of("testdomain1", "testdomain2", "testdomain5", "testdomain6");
    private static final Set<String> SECOND_PHYSICAL_DOMAINS = Set.of("testdomain4", "testdomain7");
    private static final DateTimeFormatter MYSQL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AnalyticsMapper analyticsMapper;
    private final OverviewMapper overviewMapper;

    @Override
    public HeatmapVO getHeatmap(HeatmapQueryDTO query) {
        HeatmapVO vo = new HeatmapVO();
        vo.setLevel(query.getLevel());

        List<Map<String, Object>> tpbtaRows = overviewMapper.selectTpbtaBindings();
        List<Map<String, Object>> aclRows = overviewMapper.selectAclEdges();
        List<Map<String, Object>> visibleDomainBindings = filterVisibleDomainBindings(
                overviewMapper.selectDomainBindings(),
                tpbtaRows,
                aclRows,
                overviewMapper.selectArchiveDomains()
        );
        Map<String, DomainContext> domainContextMap = buildDomainContextMap(visibleDomainBindings);

        List<RouteRecord> routes = buildLifecycleRoutes(analyticsMapper.selectLifecycleRoutes(query), domainContextMap);
        String dataOrigin = "生命周期宽表";

        if (routes.isEmpty()) {
            routes = buildArchiveRoutes(analyticsMapper.selectSdpArchiveRoutes(query), domainContextMap);
            dataOrigin = "SDP 历史消息记录";
        }
        if (routes.isEmpty()) {
            routes = buildSdpRoutes(analyticsMapper.selectSdpRoutes(query), domainContextMap);
            dataOrigin = "SDP 消息池";
        }
        if (routes.isEmpty()) {
            routes = buildAclRoutes(aclRows, domainContextMap, query);
            dataOrigin = "ACL 发起记录";
        }

        List<RouteRecord> filteredRoutes = routes.stream()
                .filter(route -> includeRoute(route, query))
                .toList();

        populateAxis(vo, query.getLevel(), domainContextMap, filteredRoutes);
        populateMatrix(vo, query.getLevel(), filteredRoutes);
        populateSankey(vo);
        vo.setDataOrigin(dataOrigin);
        vo.setTotalMessages(vo.getMatrix().stream().mapToLong(cell -> cell.getCount() == null ? 0L : cell.getCount()).sum());
        vo.setLatestTime(vo.getMatrix().stream()
                .map(HeatmapVO.CellVO::getLatestTime)
                .filter(Objects::nonNull)
                .max(String::compareTo)
                .orElse(null));
        return vo;
    }

    private void populateAxis(HeatmapVO vo,
                              String level,
                              Map<String, DomainContext> domainContextMap,
                              List<RouteRecord> routes) {
        if ("domain".equals(level)) {
            List<String> domains = routes.stream()
                    .flatMap(route -> List.of(route.sourceDomain, route.targetDomain).stream())
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new))
                    .stream()
                    .sorted(Comparator.comparingInt(this::extractNumericSuffix).thenComparing(item -> item))
                    .toList();
            if (!domains.isEmpty()) {
                vo.setXAxis(domains);
                vo.setYAxis(domains);
                return;
            }
            domains = domainContextMap.values().stream()
                    .map(context -> context.domain)
                    .sorted(Comparator.comparingInt(this::extractNumericSuffix))
                    .toList();
            vo.setXAxis(domains);
            vo.setYAxis(domains);
            return;
        }

        if ("chain".equals(level)) {
            LinkedHashSet<String> chains = routes.stream()
                    .flatMap(route -> List.of(route.sourceChain, route.targetChain).stream())
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (chains.isEmpty()) {
                chains = domainContextMap.values().stream()
                    .map(context -> context.physicalLabel)
                    .filter(Objects::nonNull)
                    .sorted()
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            }
            vo.setXAxis(List.copyOf(chains));
            vo.setYAxis(List.copyOf(chains));
            return;
        }

        LinkedHashSet<String> apps = routes.stream()
                .flatMap(route -> List.of(normalizeApp(route.sourceApp), normalizeApp(route.targetApp)).stream())
                .filter(item -> item != null && !item.isBlank())
                .sorted()
                .collect(Collectors.toCollection(LinkedHashSet::new));
        vo.setXAxis(List.copyOf(apps));
        vo.setYAxis(List.copyOf(apps));
    }

    private void populateMatrix(HeatmapVO vo, String level, List<RouteRecord> routes) {
        Map<String, AggregateBucket> buckets = new LinkedHashMap<>();
        for (RouteRecord route : routes) {
            String sourceKey = resolveKey(route, level, true);
            String targetKey = resolveKey(route, level, false);
            if (sourceKey == null || targetKey == null) {
                continue;
            }
            String bucketKey = sourceKey + "->" + targetKey;
            AggregateBucket bucket = buckets.computeIfAbsent(bucketKey, key -> new AggregateBucket(sourceKey, targetKey, route.sourceChain, route.targetChain));
            bucket.addRoute(route, level);
        }

        for (AggregateBucket bucket : buckets.values()) {
            HeatmapVO.CellVO cell = new HeatmapVO.CellVO();
            cell.setSource(bucket.source);
            cell.setTarget(bucket.target);
            cell.setSourceChain(bucket.sourceChain);
            cell.setTargetChain(bucket.targetChain);
            cell.setCount(bucket.count);
            cell.setSuccessRate(bucket.count == 0 ? 0D : ((double) bucket.successCount / (double) bucket.count));
            cell.setAvgLatencyMs(bucket.count == 0 ? 0D : (double) bucket.totalLatencyMs / (double) bucket.count);
            cell.setLatestTime(bucket.latestTime);
            cell.setAppPairs(new ArrayList<>(bucket.appPairs));
            cell.setDetails(bucket.buildDetails());
            vo.getMatrix().add(cell);
        }
    }

    private void populateSankey(HeatmapVO vo) {
        for (HeatmapVO.CellVO cell : vo.getMatrix()) {
            addSankey(vo, cell.getSource(), "Relayer", cell.getCount());
            addSankey(vo, "Relayer", cell.getTarget(), cell.getCount());
        }
    }

    private List<RouteRecord> buildLifecycleRoutes(List<Map<String, Object>> rows, Map<String, DomainContext> domainContextMap) {
        List<RouteRecord> routes = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String sourceDomain = RowValueUtils.asString(row.get("sourceDomain"));
            String targetDomain = RowValueUtils.asString(row.get("targetDomain"));
            DomainContext sourceContext = resolveDomainContext(sourceDomain, RowValueUtils.asString(row.get("sourceBlockchainId")), domainContextMap);
            DomainContext targetContext = resolveDomainContext(targetDomain, RowValueUtils.asString(row.get("targetBlockchainId")), domainContextMap);
            RouteRecord route = new RouteRecord();
            route.sourceDomain = sourceDomain;
            route.targetDomain = targetDomain;
            route.sourceChain = sourceContext.physicalLabel;
            route.targetChain = targetContext.physicalLabel;
            route.sourceApp = RowValueUtils.asString(row.get("sourceApp"));
            route.targetApp = RowValueUtils.asString(row.get("targetApp"));
            route.eventTime = RowValueUtils.asString(row.get("eventTime"));
            route.latencyMs = RowValueUtils.asLong(row.get("totalDurationMs"));
            route.success = "SUCCESS".equalsIgnoreCase(RowValueUtils.asString(row.get("overallStatus")));
            route.note = "来源：生命周期宽表";
            routes.add(route);
        }
        return routes;
    }

    private List<RouteRecord> buildArchiveRoutes(List<Map<String, Object>> rows, Map<String, DomainContext> domainContextMap) {
        List<RouteRecord> routes = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String sourceDomain = RowValueUtils.asString(row.get("sourceDomain"));
            String targetDomain = RowValueUtils.asString(row.get("targetDomain"));
            DomainContext sourceContext = resolveDomainContext(sourceDomain, RowValueUtils.asString(row.get("sourceBlockchainId")), domainContextMap);
            DomainContext targetContext = resolveDomainContext(targetDomain, RowValueUtils.asString(row.get("targetBlockchainId")), domainContextMap);
            RouteRecord route = new RouteRecord();
            route.sourceDomain = sourceDomain;
            route.targetDomain = targetDomain;
            route.sourceChain = sourceContext.physicalLabel;
            route.targetChain = targetContext.physicalLabel;
            route.sourceApp = normalizeApp(RowValueUtils.asString(row.get("sourceApp")));
            route.targetApp = normalizeApp(RowValueUtils.asString(row.get("targetApp")));
            route.eventTime = RowValueUtils.asString(row.get("eventTime"));
            route.latencyMs = RowValueUtils.asLong(row.get("totalDurationMs"));
            route.success = "SUCCESS".equalsIgnoreCase(RowValueUtils.asString(row.get("overallStatus")));
            route.note = "来源：SDP 历史消息记录";
            routes.add(route);
        }
        return routes;
    }

    private List<RouteRecord> buildSdpRoutes(List<Map<String, Object>> rows, Map<String, DomainContext> domainContextMap) {
        List<RouteRecord> routes = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String sourceDomain = RowValueUtils.asString(row.get("sourceDomain"));
            String targetDomain = RowValueUtils.asString(row.get("targetDomain"));
            DomainContext sourceContext = resolveDomainContext(sourceDomain, RowValueUtils.asString(row.get("sourceBlockchainId")), domainContextMap);
            DomainContext targetContext = resolveDomainContext(targetDomain, RowValueUtils.asString(row.get("targetBlockchainId")), domainContextMap);
            RouteRecord route = new RouteRecord();
            route.sourceDomain = sourceDomain;
            route.targetDomain = targetDomain;
            route.sourceChain = sourceContext.physicalLabel;
            route.targetChain = targetContext.physicalLabel;
            route.sourceApp = normalizeApp(RowValueUtils.asString(row.get("sourceApp")));
            route.targetApp = normalizeApp(RowValueUtils.asString(row.get("targetApp")));
            route.eventTime = RowValueUtils.asString(row.get("eventTime"));
            route.latencyMs = RowValueUtils.asLong(row.get("totalDurationMs"));
            route.success = "SUCCESS".equalsIgnoreCase(RowValueUtils.asString(row.get("overallStatus")));
            route.note = "来源：SDP 消息池";
            routes.add(route);
        }
        return routes;
    }

    private List<RouteRecord> buildAclRoutes(List<Map<String, Object>> aclRows,
                                             Map<String, DomainContext> domainContextMap,
                                             HeatmapQueryDTO query) {
        List<RouteRecord> routes = new ArrayList<>();
        for (Map<String, Object> row : aclRows) {
            String sourceDomain = RowValueUtils.asString(row.get("grantDomain"));
            String targetDomain = RowValueUtils.asString(row.get("ownerDomain"));
            if (!domainContextMap.containsKey(sourceDomain) || !domainContextMap.containsKey(targetDomain)) {
                continue;
            }
            String eventTime = RowValueUtils.asString(row.get("gmtCreate"));
            if (!withinRange(eventTime, query.getFrom(), query.getTo())) {
                continue;
            }
            DomainContext sourceContext = resolveDomainContext(sourceDomain, null, domainContextMap);
            DomainContext targetContext = resolveDomainContext(targetDomain, null, domainContextMap);
            RouteRecord route = new RouteRecord();
            route.sourceDomain = sourceDomain;
            route.targetDomain = targetDomain;
            route.sourceChain = sourceContext.physicalLabel;
            route.targetChain = targetContext.physicalLabel;
            route.sourceApp = normalizeApp(RowValueUtils.asString(row.get("grantIdentity")));
            route.targetApp = normalizeApp(RowValueUtils.asString(row.get("ownerIdentity")));
            route.eventTime = eventTime;
            route.latencyMs = 0L;
            route.success = false;
            route.note = "当前仅确认源链已发起，待 Relayer 接收";
            routes.add(route);
        }
        return routes;
    }

    private boolean includeRoute(RouteRecord route, HeatmapQueryDTO query) {
        boolean excludeSelfLoop = query.getExcludeSelfLoop() == null || query.getExcludeSelfLoop();
        if (!excludeSelfLoop) {
            return true;
        }
        return !Objects.equals(resolveKey(route, query.getLevel(), true), resolveKey(route, query.getLevel(), false));
    }

    private boolean withinRange(String eventTime, String from, String to) {
        if (eventTime == null || eventTime.isBlank()) {
            return true;
        }
        try {
            LocalDateTime current = LocalDateTime.parse(eventTime, MYSQL_TIME);
            if (from != null && !from.isBlank() && current.isBefore(LocalDateTime.parse(from, MYSQL_TIME))) {
                return false;
            }
            if (to != null && !to.isBlank() && current.isAfter(LocalDateTime.parse(to, MYSQL_TIME))) {
                return false;
            }
            return true;
        } catch (Exception ignore) {
            return true;
        }
    }

    private String resolveKey(RouteRecord route, String level, boolean source) {
        if ("chain".equals(level)) {
            return source ? route.sourceChain : route.targetChain;
        }
        if ("app".equals(level)) {
            return source ? normalizeApp(route.sourceApp) : normalizeApp(route.targetApp);
        }
        return source ? route.sourceDomain : route.targetDomain;
    }

    private Map<String, DomainContext> buildDomainContextMap(List<Map<String, Object>> visibleDomainBindings) {
        Map<String, String> endpointToProduct = new LinkedHashMap<>();
        for (Map<String, Object> row : visibleDomainBindings) {
            String endpoint = resolvePhysicalEndpoint(row);
            endpointToProduct.putIfAbsent(endpoint, ChainProfileUtils.normalizeProduct(
                    RowValueUtils.asString(row.get("blockchainProduct")),
                    RowValueUtils.asString(row.get("product")),
                    endpoint,
                    RowValueUtils.asString(row.get("blockchainId"))
            ));
        }

        Map<String, String> endpointToLabel = new LinkedHashMap<>();
        Map<String, Integer> productCounter = new HashMap<>();
        for (Map.Entry<String, String> entry : endpointToProduct.entrySet()) {
            int current = productCounter.getOrDefault(entry.getValue(), 0);
            endpointToLabel.put(entry.getKey(), ChainProfileUtils.buildChainLabel(entry.getValue(), current));
            productCounter.put(entry.getValue(), current + 1);
        }

        Map<String, DomainContext> map = new LinkedHashMap<>();
        for (Map<String, Object> row : visibleDomainBindings) {
            String domain = RowValueUtils.asString(row.get("domain"));
            String blockchainId = RowValueUtils.asString(row.get("blockchainId"));
            String endpoint = resolvePhysicalEndpoint(row);
            DomainContext context = new DomainContext();
            context.domain = domain;
            context.blockchainId = blockchainId;
            context.physicalEndpoint = endpoint;
            context.physicalLabel = endpointToLabel.get(endpoint);
            map.put(domain, context);
        }
        return map;
    }

    private List<Map<String, Object>> filterVisibleDomainBindings(List<Map<String, Object>> domainBindings,
                                                                  List<Map<String, Object>> tpbtaRows,
                                                                  List<Map<String, Object>> aclRows,
                                                                  List<Map<String, Object>> archiveDomains) {
        Set<String> tpbtaDomains = tpbtaRows.stream()
                .map(item -> RowValueUtils.asString(item.get("senderDomain")))
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        Set<String> tpbtaChainIds = tpbtaRows.stream()
                .map(item -> RowValueUtils.asString(item.get("blockchainId")))
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        Set<String> aclDomainNames = aclRows.stream()
                .flatMap(item -> List.of(
                        RowValueUtils.asString(item.get("grantDomain")),
                        RowValueUtils.asString(item.get("ownerDomain"))
                ).stream())
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        Set<String> archiveDomainNames = archiveDomains.stream()
                .map(item -> RowValueUtils.asString(item.get("domain")))
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        Set<String> archiveChainIds = archiveDomains.stream()
                .map(item -> RowValueUtils.asString(item.get("blockchainId")))
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));

        return domainBindings.stream()
                .filter(item -> {
                    String domain = RowValueUtils.asString(item.get("domain"));
                    String chainId = RowValueUtils.asString(item.get("blockchainId"));
                    if (domain == null || chainId == null) {
                        return false;
                    }
                    return BASELINE_DOMAINS.contains(domain)
                            || tpbtaDomains.contains(domain)
                            || tpbtaChainIds.contains(chainId)
                            || aclDomainNames.contains(domain)
                            || archiveDomainNames.contains(domain)
                            || archiveChainIds.contains(chainId);
                })
                .sorted(Comparator.comparingInt(item -> extractNumericSuffix(RowValueUtils.asString(item.get("domain")))))
                .toList();
    }

    private DomainContext resolveDomainContext(String domain, String blockchainId, Map<String, DomainContext> domainContextMap) {
        DomainContext context = domainContextMap.get(domain);
        if (context != null) {
            return context;
        }
        DomainContext fallback = new DomainContext();
        fallback.domain = domain;
        fallback.blockchainId = blockchainId;
        fallback.physicalEndpoint = blockchainId;
        fallback.physicalLabel = normalizePhysicalLabel(blockchainId, domain);
        return fallback;
    }

    private String normalizePhysicalLabel(String blockchainId, String domain) {
        String value = blockchainId == null || blockchainId.isBlank() ? domain : blockchainId;
        if (value == null || value.isBlank()) {
            return "未识别物理链";
        }
        return ChainProfileUtils.displayProductName(ChainProfileUtils.normalizeProduct(value, domain));
    }

    private String resolvePhysicalEndpoint(Map<String, Object> row) {
        String endpoint = ChainProfileUtils.extractEndpoint(RowValueUtils.asString(row.get("blockchainProperties")));
        if (endpoint != null) {
            return endpoint;
        }
        String blockchainId = RowValueUtils.asString(row.get("blockchainId"));
        String domain = RowValueUtils.asString(row.get("domain"));
        if (FIRST_PHYSICAL_CHAIN_IDS.contains(blockchainId) || FIRST_PHYSICAL_DOMAINS.contains(domain)) {
            return "127.0.0.1:33001";
        }
        if (SECOND_PHYSICAL_CHAIN_IDS.contains(blockchainId) || SECOND_PHYSICAL_DOMAINS.contains(domain)) {
            return "127.0.0.1:43001";
        }
        return blockchainId == null || blockchainId.isBlank() ? "unknown-chain" : blockchainId;
    }

    private int extractNumericSuffix(String value) {
        if (value == null) {
            return Integer.MAX_VALUE;
        }
        Matcher matcher = Pattern.compile("(\\d+)(?!.*\\d)").matcher(value);
        if (!matcher.find()) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException ignore) {
            return Integer.MAX_VALUE;
        }
    }

    private String normalizeApp(String app) {
        if (app == null || app.isBlank()) {
            return "未识别应用";
        }
        return app;
    }

    private void addSankey(HeatmapVO vo, String source, String target, Long value) {
        ensureNode(vo, source);
        ensureNode(vo, target);
        HeatmapVO.LinkVO link = new HeatmapVO.LinkVO();
        link.setSource(source);
        link.setTarget(target);
        link.setValue(value);
        vo.getSankey().getLinks().add(link);
    }

    private void ensureNode(HeatmapVO vo, String name) {
        boolean exists = vo.getSankey().getNodes().stream().anyMatch(node -> name.equals(node.getName()));
        if (!exists) {
            HeatmapVO.NodeVO node = new HeatmapVO.NodeVO();
            node.setName(name);
            vo.getSankey().getNodes().add(node);
        }
    }

    private static final class DomainContext {
        private String domain;
        private String blockchainId;
        private String physicalEndpoint;
        private String physicalLabel;
    }

    private static final class RouteRecord {
        private String sourceDomain;
        private String targetDomain;
        private String sourceChain;
        private String targetChain;
        private String sourceApp;
        private String targetApp;
        private String eventTime;
        private Long latencyMs;
        private boolean success;
        private String note;
    }

    private static final class AggregateBucket {
        private final String source;
        private final String target;
        private final String sourceChain;
        private final String targetChain;
        private long count;
        private long successCount;
        private long totalLatencyMs;
        private String latestTime;
        private final Set<String> appPairs = new LinkedHashSet<>();
        private final Map<String, DetailBucket> detailBuckets = new LinkedHashMap<>();

        private AggregateBucket(String source, String target, String sourceChain, String targetChain) {
            this.source = source;
            this.target = target;
            this.sourceChain = sourceChain;
            this.targetChain = targetChain;
        }

        private void addRoute(RouteRecord route, String level) {
            count++;
            if (route.success) {
                successCount++;
            }
            totalLatencyMs += route.latencyMs == null ? 0L : route.latencyMs;
            if (route.eventTime != null && (latestTime == null || route.eventTime.compareTo(latestTime) > 0)) {
                latestTime = route.eventTime;
            }
            appPairs.add(route.sourceApp + " -> " + route.targetApp);

            String detailKey = switch (level) {
                case "chain" -> route.sourceDomain + "->" + route.targetDomain;
                case "app" -> route.sourceDomain + "|" + route.targetDomain;
                default -> route.sourceApp + "->" + route.targetApp;
            };
            DetailBucket detailBucket = detailBuckets.computeIfAbsent(detailKey, key -> new DetailBucket(route));
            detailBucket.add(route);
        }

        private List<HeatmapVO.DetailVO> buildDetails() {
            return detailBuckets.values().stream()
                    .map(DetailBucket::toDetail)
                    .sorted(Comparator.comparing(HeatmapVO.DetailVO::getCount, Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
        }
    }

    private static final class DetailBucket {
        private final HeatmapVO.DetailVO detail = new HeatmapVO.DetailVO();

        private DetailBucket(RouteRecord route) {
            detail.setSource(route.sourceChain);
            detail.setTarget(route.targetChain);
            detail.setSourceChain(route.sourceChain);
            detail.setTargetChain(route.targetChain);
            detail.setSourceDomain(route.sourceDomain);
            detail.setTargetDomain(route.targetDomain);
            detail.setSourceApp(route.sourceApp);
            detail.setTargetApp(route.targetApp);
            detail.setViaDomains(route.sourceDomain + " -> " + route.targetDomain);
            detail.setCount(0L);
            detail.setSuccessRate(0D);
            detail.setAvgLatencyMs(0D);
            detail.setNote(route.note);
        }

        private void add(RouteRecord route) {
            detail.setCount(detail.getCount() + 1);
            if (route.success) {
                detail.setSuccessRate(detail.getSuccessRate() + 1D);
            }
            detail.setAvgLatencyMs(detail.getAvgLatencyMs() + (route.latencyMs == null ? 0D : route.latencyMs.doubleValue()));
            if (route.eventTime != null && (detail.getLatestTime() == null || route.eventTime.compareTo(detail.getLatestTime()) > 0)) {
                detail.setLatestTime(route.eventTime);
            }
        }

        private HeatmapVO.DetailVO toDetail() {
            if (detail.getCount() != null && detail.getCount() > 0) {
                detail.setSuccessRate(detail.getSuccessRate() / detail.getCount());
                detail.setAvgLatencyMs(detail.getAvgLatencyMs() / detail.getCount());
            }
            return detail;
        }
    }
}
