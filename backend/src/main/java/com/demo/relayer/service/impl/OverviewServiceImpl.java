package com.demo.relayer.service.impl;

import com.demo.relayer.mapper.OverviewMapper;
import com.demo.relayer.model.dto.LiveFeedQueryDTO;
import com.demo.relayer.model.vo.LiveFeedItemVO;
import com.demo.relayer.model.vo.LiveFeedPageVO;
import com.demo.relayer.model.vo.OverviewSummaryVO;
import com.demo.relayer.model.vo.OverviewTopologyVO;
import com.demo.relayer.service.OverviewService;
import com.demo.relayer.util.ChainProfileUtils;
import com.demo.relayer.util.JsonPayloadUtils;
import com.demo.relayer.util.RowValueUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OverviewServiceImpl implements OverviewService {

    private static final List<String> BASELINE_DOMAINS = List.of("testdomain1", "testdomain2");
    private static final List<Double> COMMITTEE_X = List.of(28D, 42D, 58D, 72D);
    private static final List<Double> COMMITTEE_Y = List.of(88D, 95D, 88D, 95D);
    private static final double PHYSICAL_CHAIN_Y = 34D;
    private static final double DOMAIN_Y = 10D;
    private static final Set<String> FIRST_PHYSICAL_CHAIN_IDS = Set.of("eth01.id", "eth02.id", "eth05.id", "eth06.id");
    private static final Set<String> SECOND_PHYSICAL_CHAIN_IDS = Set.of("eth04.id", "eth07.id");
    private static final Set<String> FIRST_PHYSICAL_DOMAINS = Set.of("testdomain1", "testdomain2", "testdomain5", "testdomain6");
    private static final Set<String> SECOND_PHYSICAL_DOMAINS = Set.of("testdomain4", "testdomain7");
    private static final DateTimeFormatter MYSQL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OverviewMapper overviewMapper;

    @Override
    public OverviewSummaryVO getSummary() {
        OverviewSummaryVO vo = new OverviewSummaryVO();
        Map<String, Object> row = overviewMapper.selectOverviewSummary();
        List<Map<String, Object>> tpbtaRows = overviewMapper.selectTpbtaBindings();
        List<Map<String, Object>> aclRows = overviewMapper.selectAclEdges();
        List<Map<String, Object>> visibleDomainBindings = filterVisibleDomainBindings(
                overviewMapper.selectDomainBindings(),
                tpbtaRows,
                aclRows,
                overviewMapper.selectArchiveDomains()
        );
        List<Map<String, Object>> pluginRows = overviewMapper.selectPluginServers();
        List<Map<String, Object>> ptcServices = overviewMapper.selectPtcServices();
        List<Map<String, Object>> trustRoots = selectCommitteeTrustRoots();
        Map<String, Object> archiveSummary = overviewMapper.selectSdpArchiveSummary();
        Map<String, PhysicalChainGroup> physicalGroups = buildPhysicalGroups(visibleDomainBindings, tpbtaRows);
        List<LiveFeedItemVO> poolFeed = buildPoolFeed(visibleDomainBindings);

        long messageTotal = RowValueUtils.asLong(row == null ? null : row.get("messageTotal"));
        long successCount = RowValueUtils.asLong(row == null ? null : row.get("successCount"));
        long processingCount = RowValueUtils.asLong(row == null ? null : row.get("processingCount"));
        long failedCount = RowValueUtils.asLong(row == null ? null : row.get("failedCount"));
        long activeUcpCount = RowValueUtils.asLong(row == null ? null : row.get("activeUcpCount"));
        List<LiveFeedItemVO> pendingAclFeed = buildPendingAclFeed(aclRows, visibleDomainBindings);
        long poolProcessingCount = poolFeed.stream().filter(item -> "PROCESSING".equalsIgnoreCase(item.getStatus())).count();
        long poolFailedCount = poolFeed.stream().filter(item -> "FAILED".equalsIgnoreCase(item.getStatus())).count();
        long poolSuccessCount = poolFeed.stream().filter(item -> "SUCCESS".equalsIgnoreCase(item.getStatus())).count();
        long poolActiveUcpCount = poolFeed.stream()
                .filter(item -> "PROCESSING".equalsIgnoreCase(item.getStatus()) && item.getUcpId() != null && !item.getUcpId().isBlank())
                .count();
        if (messageTotal == 0) {
            long archiveTotal = RowValueUtils.asLong(archiveSummary == null ? null : archiveSummary.get("messageTotal"));
            long archiveSuccess = RowValueUtils.asLong(archiveSummary == null ? null : archiveSummary.get("successCount"));
            long archiveFailed = RowValueUtils.asLong(archiveSummary == null ? null : archiveSummary.get("failedCount"));
            messageTotal = archiveTotal + poolFeed.size();
            successCount = archiveSuccess + poolSuccessCount;
            failedCount = archiveFailed + poolFailedCount;
            processingCount = poolProcessingCount;
            activeUcpCount = poolActiveUcpCount;

            if (archiveTotal > 0 || !poolFeed.isEmpty()) {
                vo.setCurrentTps(RowValueUtils.asDouble(archiveSummary.get("currentTps")));
                vo.setAvgLatencyMs(RowValueUtils.asDouble(archiveSummary.get("avgLatencyMs")));
            }
        } else if (!poolFeed.isEmpty()) {
            processingCount = poolProcessingCount;
            activeUcpCount = poolActiveUcpCount;
        }

        Map<String, Integer> subtypeCounts = ChainProfileUtils.countBySubtype(
                physicalGroups.values().stream().map(item -> item.subtype).toList()
        );
        vo.setPublicChainCount(subtypeCounts.getOrDefault("publicChain", 0));
        vo.setConsortiumChainCount(subtypeCounts.getOrDefault("consortiumChain", 0));
        vo.setPluginCount(pluginRows.size());
        vo.setDomainCount(visibleDomainBindings.size());
        vo.setMessageTotal(messageTotal);
        vo.setSuccessCount(successCount);
        vo.setProcessingCount(processingCount);
        vo.setFailedCount(failedCount);
        if (vo.getCurrentTps() == null || vo.getCurrentTps() == 0D) {
            vo.setCurrentTps(RowValueUtils.asDouble(row == null ? null : row.get("currentTps")));
        }
        if (vo.getAvgLatencyMs() == null || vo.getAvgLatencyMs() == 0D) {
            vo.setAvgLatencyMs(RowValueUtils.asDouble(row == null ? null : row.get("avgLatencyMs")));
        }
        vo.setActiveUcpCount(activeUcpCount);

        OverviewSummaryVO.ComponentStatusVO component = vo.getComponentStatus();
        component.setRelayer("UP");
        component.setPluginServer(pluginRows.isEmpty() ? "DOWN" : "UP");
        component.setLocalChain(physicalGroups.isEmpty() ? "DOWN" : "RUNNING");
        component.setPtc(ptcServices.isEmpty() ? "PENDING" : "REGISTERED");

        vo.getComponentGroups().add(buildRelayerGroup());
        vo.getComponentGroups().add(buildPluginGroup(pluginRows));
        vo.getComponentGroups().add(buildPhysicalChainGroup(physicalGroups));
        vo.getComponentGroups().add(buildPtcGroup(ptcServices, trustRoots));
        return vo;
    }

    @Override
    public OverviewTopologyVO getTopology() {
        OverviewTopologyVO vo = new OverviewTopologyVO();
        Map<String, Object> meta = overviewMapper.selectTopologyMeta();
        List<Map<String, Object>> tpbtaRows = overviewMapper.selectTpbtaBindings();
        List<Map<String, Object>> aclRows = overviewMapper.selectAclEdges();
        List<Map<String, Object>> visibleDomainBindings = filterVisibleDomainBindings(
                overviewMapper.selectDomainBindings(),
                tpbtaRows,
                aclRows,
                overviewMapper.selectArchiveDomains()
        );
        List<Map<String, Object>> trustRoots = selectCommitteeTrustRoots();
        Map<String, PhysicalChainGroup> physicalGroups = buildPhysicalGroups(visibleDomainBindings, tpbtaRows);

        addRelayerNode(vo);
        addCommitteeNodes(vo, trustRoots);
        addPhysicalChainAndDomainNodes(vo, physicalGroups);
        addAclEdges(vo, visibleDomainBindings);
        vo.getPayload().setFlows(buildTopologyFlows(physicalGroups, trustRoots, visibleDomainBindings));

        if (meta != null) {
            vo.getMeta().setChannelReady(RowValueUtils.asLong(meta.get("channelCount")) > 0);
            vo.getMeta().setBtaReady(RowValueUtils.asLong(meta.get("btaCount")) > 0);
            vo.getMeta().setTpbtaReady(RowValueUtils.asLong(meta.get("tpbtaCount")) > 0);
        }
        return vo;
    }

    @Override
    public LiveFeedPageVO getLiveFeed(LiveFeedQueryDTO query) {
        LiveFeedPageVO page = new LiveFeedPageVO();
        List<LiveFeedItemVO> records = overviewMapper.selectLiveFeed(query);
        Long total = overviewMapper.countLiveFeed(query);
        if (total != null && total > 0 && records != null && !records.isEmpty()) {
            page.setTotal(total);
            page.setRecords(records);
            return page;
        }

        List<Map<String, Object>> tpbtaRows = overviewMapper.selectTpbtaBindings();
        List<Map<String, Object>> aclRows = overviewMapper.selectAclEdges();
        List<Map<String, Object>> visibleDomainBindings = filterVisibleDomainBindings(
                overviewMapper.selectDomainBindings(),
                tpbtaRows,
                aclRows,
                overviewMapper.selectArchiveDomains()
        );
        List<LiveFeedItemVO> mergedRecords = buildMergedRuntimeFeed(query, visibleDomainBindings, aclRows);
        if (!mergedRecords.isEmpty()) {
            page.setTotal((long) mergedRecords.size());
            int from = Math.min(query.getOffset(), mergedRecords.size());
            int to = Math.min(from + query.getSize(), mergedRecords.size());
            page.setRecords(mergedRecords.subList(from, to));
            return page;
        }
        List<LiveFeedItemVO> pendingFeed = buildPendingAclFeed(aclRows, visibleDomainBindings);
        List<LiveFeedItemVO> filtered = pendingFeed.stream()
                .filter(item -> query.getStatus() == null || query.getStatus().isBlank() || query.getStatus().equalsIgnoreCase(item.getStatus()))
                .filter(item -> query.getSourceDomain() == null || query.getSourceDomain().isBlank() || query.getSourceDomain().equals(item.getSourceDomain()))
                .filter(item -> query.getTargetDomain() == null || query.getTargetDomain().isBlank() || query.getTargetDomain().equals(item.getTargetDomain()))
                .toList();

        int from = Math.min(query.getOffset(), filtered.size());
        int to = Math.min(from + query.getSize(), filtered.size());
        page.setTotal((long) filtered.size());
        page.setRecords(filtered.subList(from, to));
        return page;
    }

    private OverviewSummaryVO.ComponentGroupVO buildRelayerGroup() {
        OverviewSummaryVO.ComponentGroupVO group = new OverviewSummaryVO.ComponentGroupVO();
        group.setKey("relayer");
        group.setLabel("中继服务");
        group.getInstances().add(componentInstance("relayer-1", "Relayer 主节点", "UP", "监听入口 127.0.0.1:8088"));
        return group;
    }

    private OverviewSummaryVO.ComponentGroupVO buildPluginGroup(List<Map<String, Object>> pluginRows) {
        OverviewSummaryVO.ComponentGroupVO group = new OverviewSummaryVO.ComponentGroupVO();
        group.setKey("plugin");
        group.setLabel("插件服务");
        for (Map<String, Object> row : pluginRows) {
            String id = RowValueUtils.asString(row.get("psId"));
            String address = RowValueUtils.asString(row.get("address"));
            String status = RowValueUtils.asInt(row.get("state")) == 1 ? "UP" : "DOWN";
            int domainCount = RowValueUtils.splitCommaValues(row.get("domainsServing")).size();
            group.getInstances().add(componentInstance(
                    "plugin-" + id,
                    id,
                    status,
                    address + " · 已服务 " + domainCount + " 个域名"
            ));
        }
        return group;
    }

    private OverviewSummaryVO.ComponentGroupVO buildPhysicalChainGroup(Map<String, PhysicalChainGroup> physicalGroups) {
        OverviewSummaryVO.ComponentGroupVO group = new OverviewSummaryVO.ComponentGroupVO();
        group.setKey("chain");
        group.setLabel("物理链概览");
        for (PhysicalChainGroup item : physicalGroups.values()) {
            String logicalDomains = String.join("、", item.domains.stream().map(domain -> domain.domain).toList());
            String detail = item.endpoint
                    + " · 逻辑域 " + item.domains.size()
                    + " 个"
                    + (item.tpbtaCount > 0 ? " · TPBTA " + item.tpbtaCount + " 个" : "")
                    + " · " + logicalDomains;
            group.getInstances().add(componentInstance(
                    "physical-" + item.endpoint.replaceAll("\\W+", "-"),
                    item.label,
                    item.status,
                    detail
            ));
        }
        return group;
    }

    private OverviewSummaryVO.ComponentGroupVO buildPtcGroup(List<Map<String, Object>> ptcServices, List<Map<String, Object>> trustRoots) {
        OverviewSummaryVO.ComponentGroupVO group = new OverviewSummaryVO.ComponentGroupVO();
        group.setKey("ptc");
        group.setLabel("PTC 委员会");
        int committeeCount = extractCommitteeNodes(trustRoots).size();
        for (Map<String, Object> row : ptcServices) {
            String serviceId = RowValueUtils.asString(row.get("serviceId"));
            String status = RowValueUtils.asInt(row.get("state")) == 0 ? "REGISTERED" : "RUNNING";
            group.getInstances().add(componentInstance(
                    "ptc-" + serviceId,
                    serviceId,
                    status,
                    "委员会节点 " + committeeCount + " 个"
            ));
        }
        return group;
    }

    private OverviewSummaryVO.ComponentInstanceVO componentInstance(String id, String name, String status, String detail) {
        OverviewSummaryVO.ComponentInstanceVO instance = new OverviewSummaryVO.ComponentInstanceVO();
        instance.setId(id);
        instance.setName(name);
        instance.setStatus(status);
        instance.setDetail(detail);
        return instance;
    }

    private void addRelayerNode(OverviewTopologyVO vo) {
        vo.getNodes().add(node(
                "relayer",
                "relayer",
                "Relayer 中继核心",
                "UP",
                mapOf("role", "center", "host", "127.0.0.1:8088", "x", 50, "y", 58)
        ));
    }

    private void addCommitteeNodes(OverviewTopologyVO vo, List<Map<String, Object>> trustRoots) {
        List<Map<String, Object>> committeeNodes = extractCommitteeNodes(trustRoots);
        if (committeeNodes.isEmpty()) {
            return;
        }
        String committeeId = RowValueUtils.asString(JsonPayloadUtils.parseMap(trustRoots.get(0).get("networkInfoJson")).get("committee_id"));
        for (int index = 0; index < committeeNodes.size(); index++) {
            Map<String, Object> node = committeeNodes.get(index);
            String nodeId = RowValueUtils.asString(node.get("node_id"));
            String endpoint = RowValueUtils.asString(node.get("endpoint"));
            String topologyNodeId = "ptc:" + nodeId;
            vo.getNodes().add(node(
                    topologyNodeId,
                    "ptc",
                    "Node " + (index + 1),
                    "RUNNING",
                    mapOf(
                            "x", COMMITTEE_X.get(Math.min(index, COMMITTEE_X.size() - 1)),
                            "y", COMMITTEE_Y.get(Math.min(index, COMMITTEE_Y.size() - 1)),
                            "committeeId", committeeId == null ? "default" : committeeId,
                            "memberNo", index + 1,
                            "nodeId", nodeId == null ? ("node" + (index + 1)) : nodeId,
                            "endpoint", endpoint
                    )
            ));
            vo.getEdges().add(edge("relayer", topologyNodeId, "RUNNING", "委员会校验"));
        }
    }

    private void addPhysicalChainAndDomainNodes(OverviewTopologyVO vo, Map<String, PhysicalChainGroup> physicalGroups) {
        List<PhysicalChainGroup> groups = new ArrayList<>(physicalGroups.values());
        int totalChains = groups.size();
        for (int chainIndex = 0; chainIndex < groups.size(); chainIndex++) {
            PhysicalChainGroup group = groups.get(chainIndex);
            double chainX = resolveChainX(chainIndex, totalChains);
            vo.getNodes().add(node(
                    "chain:" + group.groupId,
                    "chain",
                    group.label,
                    group.status,
                    mapOf(
                            "x", chainX,
                            "y", PHYSICAL_CHAIN_Y,
                            "blockchainId", group.groupId,
                            "blockchainProduct", group.blockchainProduct,
                            "subtype", group.subtype,
                            "physicalEndpoint", group.endpoint,
                            "physicalChain", true,
                            "tpbtaRegistered", group.tpbtaCount > 0,
                            "tpbtaCount", group.tpbtaCount,
                            "domainCount", group.domains.size(),
                            "logicalChains", group.domains.stream().map(item -> item.blockchainId).toList()
                    )
            ));
            vo.getEdges().add(edge("chain:" + group.groupId, "relayer", group.tpbtaCount > 0 ? "REGISTERED" : "UP", "链路接入"));

            List<DomainBindingView> domains = group.domains;
            int count = domains.size();
            for (int index = 0; index < count; index++) {
                DomainBindingView domain = domains.get(index);
                double offset = resolveDomainOffset(index, count);
                double domainX = chainX + offset;
                double domainY = resolveDomainY(index, count);
                vo.getNodes().add(node(
                        "domain:" + domain.domain,
                        "domain",
                        domain.domain,
                        "BOUND",
                        mapOf(
                                "x", domainX,
                                "y", domainY,
                                "chainId", "chain:" + group.groupId,
                                "blockchainId", domain.blockchainId,
                                "physicalEndpoint", group.endpoint,
                                "tpbtaRegistered", domain.tpbtaRegistered,
                                "ptcServiceId", domain.ptcServiceId,
                                "logicalAlias", domain.alias
                        )
                ));
                vo.getEdges().add(edge("domain:" + domain.domain, "chain:" + group.groupId, "BOUND", "域名挂载"));
            }
        }
    }

    private double resolveChainX(int chainIndex, int totalChains) {
        if (totalChains <= 1) {
            return 50D;
        }
        double minX = 10D;
        double maxX = 90D;
        double gap = (maxX - minX) / Math.max(totalChains - 1, 1);
        return minX + chainIndex * gap;
    }

    private double resolveDomainOffset(int index, int count) {
        if (count <= 1) {
            return 0D;
        }
        double spread = count == 2 ? 4.5D : 3.8D;
        return (index - (count - 1) / 2.0) * (spread * 2);
    }

    private double resolveDomainY(int index, int count) {
        if (count <= 2) {
            return DOMAIN_Y + (index % 2 == 0 ? 0D : 5.8D);
        }
        return DOMAIN_Y + (index % 3) * 4.8D;
    }

    private void addAclEdges(OverviewTopologyVO vo, List<Map<String, Object>> visibleDomainBindings) {
        Set<String> visibleDomainIds = visibleDomainBindings.stream()
                .map(item -> "domain:" + RowValueUtils.asString(item.get("domain")))
                .collect(Collectors.toCollection(HashSet::new));
        Set<String> existingEdges = new HashSet<>();
        for (Map<String, Object> row : overviewMapper.selectAclEdges()) {
            String ownerDomain = RowValueUtils.asString(row.get("ownerDomain"));
            String grantDomain = RowValueUtils.asString(row.get("grantDomain"));
            if (!visibleDomainIds.contains("domain:" + ownerDomain) || !visibleDomainIds.contains("domain:" + grantDomain)) {
                continue;
            }
            String edgeKey = grantDomain + "->" + ownerDomain;
            if (existingEdges.add(edgeKey)) {
                vo.getEdges().add(edge("domain:" + grantDomain, "relayer", "ACL_READY", "ACL 授权"));
                vo.getEdges().add(edge("relayer", "domain:" + ownerDomain, "CHANNEL_PENDING", "待中继接收"));
            }
        }
    }

    private List<Map<String, Object>> filterVisibleDomainBindings(List<Map<String, Object>> domainBindings,
                                                                  List<Map<String, Object>> tpbtaRows,
                                                                  List<Map<String, Object>> aclRows,
                                                                  List<Map<String, Object>> archiveDomains) {
        return domainBindings.stream()
                .filter(item -> {
                    String domain = RowValueUtils.asString(item.get("domain"));
                    String chainId = RowValueUtils.asString(item.get("blockchainId"));
                    return domain != null && chainId != null;
                })
                .sorted(Comparator.comparingInt(item -> extractNumericSuffix(RowValueUtils.asString(item.get("domain")))))
                .toList();
    }

    private Map<String, PhysicalChainGroup> buildPhysicalGroups(List<Map<String, Object>> visibleDomainBindings, List<Map<String, Object>> tpbtaRows) {
        Map<String, Map<String, Object>> tpbtaByChain = tpbtaRows.stream()
                .filter(row -> RowValueUtils.asString(row.get("blockchainId")) != null)
                .collect(Collectors.toMap(
                        row -> RowValueUtils.asString(row.get("blockchainId")),
                        row -> row,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));

        Map<String, PhysicalChainGroup> groups = new LinkedHashMap<>();
        for (Map<String, Object> row : visibleDomainBindings) {
            String endpoint = resolvePhysicalEndpoint(row);
            PhysicalChainGroup group = groups.computeIfAbsent(endpoint, key -> new PhysicalChainGroup());
            group.endpoint = endpoint;
            group.groupId = "physical-" + endpoint.replaceAll("\\W+", "-");
            group.status = "RUNNING";
            if (group.blockchainProduct == null) {
                group.blockchainProduct = ChainProfileUtils.normalizeProduct(
                        RowValueUtils.asString(row.get("blockchainProduct")),
                        RowValueUtils.asString(row.get("product")),
                        endpoint,
                        RowValueUtils.asString(row.get("blockchainId"))
                );
                group.subtype = ChainProfileUtils.resolveSubtype(group.blockchainProduct);
            }
            group.domains.add(buildDomainView(row, tpbtaByChain.get(RowValueUtils.asString(row.get("blockchainId")))));
        }

        List<PhysicalChainGroup> sortedGroups = groups.values().stream()
                .sorted(Comparator.comparingInt(item -> extractNumericSuffix(item.endpoint)))
                .toList();

        Map<String, PhysicalChainGroup> ordered = new LinkedHashMap<>();
        Map<String, Integer> productCounter = new HashMap<>();
        for (int index = 0; index < sortedGroups.size(); index++) {
            PhysicalChainGroup group = sortedGroups.get(index);
            int productIndex = productCounter.getOrDefault(group.blockchainProduct, 0);
            group.label = ChainProfileUtils.buildChainLabel(group.blockchainProduct, productIndex);
            productCounter.put(group.blockchainProduct, productIndex + 1);
            group.domains = group.domains.stream()
                    .sorted(Comparator.comparingInt(item -> extractNumericSuffix(item.domain)))
                    .toList();
            group.tpbtaCount = (int) group.domains.stream().filter(item -> item.tpbtaRegistered).count();
            ordered.put(group.groupId, group);
        }
        return ordered;
    }

    private DomainBindingView buildDomainView(Map<String, Object> row, Map<String, Object> tpbta) {
        DomainBindingView view = new DomainBindingView();
        view.domain = RowValueUtils.asString(row.get("domain"));
        view.blockchainId = RowValueUtils.asString(row.get("blockchainId"));
        view.alias = RowValueUtils.asString(row.get("alias"));
        view.tpbtaRegistered = tpbta != null;
        view.ptcServiceId = RowValueUtils.asString(tpbta == null ? null : tpbta.get("ptcServiceId"));
        return view;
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

    private List<OverviewTopologyVO.FlowVO> buildTopologyFlows(Map<String, PhysicalChainGroup> physicalGroups,
                                                               List<Map<String, Object>> trustRoots,
                                                               List<Map<String, Object>> visibleDomainBindings) {
        Map<String, String> domainChainMap = new HashMap<>();
        for (PhysicalChainGroup group : physicalGroups.values()) {
            for (DomainBindingView domain : group.domains) {
                domainChainMap.put(domain.domain, "chain:" + group.groupId);
            }
        }

        LiveFeedQueryDTO query = new LiveFeedQueryDTO();
        query.setPage(1);
        query.setSize(12);
        List<LiveFeedItemVO> records = overviewMapper.selectLiveFeed(query);
        if (records == null || records.isEmpty()) {
            records = buildMergedRuntimeFeed(query, visibleDomainBindings, overviewMapper.selectAclEdges());
        }
        if (records == null || records.isEmpty()) {
            records = buildPendingAclFeed(overviewMapper.selectAclEdges(), visibleDomainBindings);
        }

        List<Map<String, Object>> committeeNodes = extractCommitteeNodes(trustRoots);
        String committeeNodeId = committeeNodes.isEmpty()
                ? null
                : "ptc:" + RowValueUtils.asString(committeeNodes.get(0).get("node_id"));

        List<OverviewTopologyVO.FlowVO> flows = new ArrayList<>();
        for (LiveFeedItemVO item : records) {
            String sourceChainId = domainChainMap.get(item.getSourceDomain());
            String targetChainId = domainChainMap.get(item.getTargetDomain());
            if (sourceChainId == null || targetChainId == null) {
                continue;
            }

            OverviewTopologyVO.FlowVO flow = new OverviewTopologyVO.FlowVO();
            flow.setId(item.getMessageKey() != null ? item.getMessageKey() : item.getMessageId());
            flow.setMessageId(item.getMessageId() != null ? item.getMessageId() : item.getMessageKey());
            flow.setUcpId(item.getUcpId());
            flow.setSourceDomainId("domain:" + item.getSourceDomain());
            flow.setSourceChainId(sourceChainId);
            flow.setTargetDomainId("domain:" + item.getTargetDomain());
            flow.setTargetChainId(targetChainId);
            flow.setCurrentPool(resolveCurrentPool(item.getCurrentStage()));
            flow.setCurrentStage(item.getCurrentStage());
            flow.setStatus(item.getStatus());
            flow.setLatencyMs(item.getDurationMs());
            flow.setStartedAt(item.getFirstSeenAt());
            flow.setCommitteeNodeId(committeeNodeId);
            flow.setSourceTxHash(item.getSourceTxHash());
            flow.setTargetTxHash(item.getTargetTxHash());
            flow.setRemark(resolveFlowRemark(item));
            flows.add(flow);
        }
        return flows;
    }

    private String resolveCurrentPool(String currentStage) {
        if (currentStage == null) {
            return "acl_pending";
        }
        return switch (currentStage) {
            case "RELAYER_CAPTURED" -> "ucp_pool";
            case "UNIFIED_PROOF_BUILT", "PTC_VERIFIED" -> "auth_msg_pool";
            case "TARGET_SUBMITTED", "TARGET_EXECUTED", "ARCHIVED" -> "sdp_msg_pool";
            default -> "acl_pending";
        };
    }

    private String resolveFlowRemark(LiveFeedItemVO item) {
        if ("SOURCE_EMITTED".equals(item.getCurrentStage())) {
            return "源链事件已发起，等待 Relayer 监听并写入统一消息池";
        }
        if ("RELAYER_CAPTURED".equals(item.getCurrentStage())) {
            return "Relayer 已捕获源链事件，正在生成统一跨链消息";
        }
        if ("PTC_VERIFIED".equals(item.getCurrentStage())) {
            return "已提交 PTC 认证，等待目标链执行";
        }
        if ("ARCHIVED".equals(item.getCurrentStage())) {
            return "目标链执行已完成，消息已形成历史记录，可查看完整成功闭环";
        }
        return null;
    }

    private List<LiveFeedItemVO> buildPendingAclFeed(List<Map<String, Object>> aclRows, List<Map<String, Object>> visibleDomainBindings) {
        Set<String> visibleDomains = visibleDomainBindings.stream()
                .map(item -> RowValueUtils.asString(item.get("domain")))
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        Set<String> emitted = new HashSet<>();
        List<LiveFeedItemVO> records = new ArrayList<>();

        for (Map<String, Object> row : aclRows) {
            String sourceDomain = RowValueUtils.asString(row.get("grantDomain"));
            String targetDomain = RowValueUtils.asString(row.get("ownerDomain"));
            if (!visibleDomains.contains(sourceDomain) || !visibleDomains.contains(targetDomain)) {
                continue;
            }
            String gmtCreate = RowValueUtils.asString(row.get("gmtCreate"));
            String key = "acl|" + sourceDomain + "|" + targetDomain + "|" + (gmtCreate == null ? "-" : gmtCreate);
            if (!emitted.add(sourceDomain + "->" + targetDomain + "@" + gmtCreate)) {
                continue;
            }

            LiveFeedItemVO item = new LiveFeedItemVO();
            item.setMessageKey(key);
            item.setMessageId(key);
            item.setSourceDomain(sourceDomain);
            item.setTargetDomain(targetDomain);
            item.setCurrentStage("SOURCE_EMITTED");
            item.setStatus("PENDING");
            item.setEnteredTargetExecution(false);
            item.setSourceTxHash(null);
            item.setTargetTxHash(null);
            item.setFirstSeenAt(toIsoTime(gmtCreate));
            item.setDurationMs(calculateDurationMs(gmtCreate));
            records.add(item);
        }

        records.sort(Comparator.comparing(LiveFeedItemVO::getFirstSeenAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return records;
    }

    private List<LiveFeedItemVO> buildPoolFeed(List<Map<String, Object>> visibleDomainBindings) {
        Set<String> visibleDomains = visibleDomainBindings.stream()
                .map(item -> RowValueUtils.asString(item.get("domain")))
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));

        return overviewMapper.selectPoolLiveFeed().stream()
                .filter(item -> item.getSourceDomain() != null && visibleDomains.contains(item.getSourceDomain()))
                .filter(item -> item.getTargetDomain() == null || visibleDomains.contains(item.getTargetDomain()))
                .sorted(Comparator.comparing(LiveFeedItemVO::getFirstSeenAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private List<LiveFeedItemVO> buildMergedRuntimeFeed(LiveFeedQueryDTO query,
                                                        List<Map<String, Object>> visibleDomainBindings,
                                                        List<Map<String, Object>> aclRows) {
        List<LiveFeedItemVO> merged = new ArrayList<>();
        merged.addAll(buildPoolFeed(visibleDomainBindings));

        LiveFeedQueryDTO fetchAllQuery = new LiveFeedQueryDTO();
        fetchAllQuery.setPage(1);
        fetchAllQuery.setSize(200);
        merged.addAll(overviewMapper.selectSdpArchiveLiveFeed(fetchAllQuery));

        if (merged.isEmpty()) {
            merged.addAll(buildPendingAclFeed(aclRows, visibleDomainBindings));
        }

        return merged.stream()
                .filter(item -> query.getStatus() == null || query.getStatus().isBlank() || query.getStatus().equalsIgnoreCase(item.getStatus()))
                .filter(item -> query.getSourceDomain() == null || query.getSourceDomain().isBlank() || query.getSourceDomain().equals(item.getSourceDomain()))
                .filter(item -> query.getTargetDomain() == null || query.getTargetDomain().isBlank() || query.getTargetDomain().equals(item.getTargetDomain()))
                .sorted(Comparator.comparing(LiveFeedItemVO::getFirstSeenAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private String toIsoTime(String mysqlTime) {
        if (mysqlTime == null || mysqlTime.isBlank()) {
            return null;
        }
        return mysqlTime.replace(" ", "T");
    }

    private Long calculateDurationMs(String mysqlTime) {
        if (mysqlTime == null || mysqlTime.isBlank()) {
            return 0L;
        }
        try {
            return Math.max(Duration.between(LocalDateTime.parse(mysqlTime, MYSQL_TIME), LocalDateTime.now()).toMillis(), 0L);
        } catch (Exception ignore) {
            return 0L;
        }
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

    private List<Map<String, Object>> selectCommitteeTrustRoots() {
        List<Map<String, Object>> trustRoots = overviewMapper.selectPtcTrustRoots();
        if (trustRoots != null && !trustRoots.isEmpty()) {
            return trustRoots;
        }
        return overviewMapper.selectEmbeddedPtcTrustRoots();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractCommitteeNodes(List<Map<String, Object>> trustRoots) {
        for (Map<String, Object> row : trustRoots) {
            Map<String, Object> networkInfo = JsonPayloadUtils.parseMap(row.get("networkInfoJson"));
            Object nodes = networkInfo.get("nodes");
            if (nodes instanceof List<?> list) {
                return list.stream()
                        .filter(Map.class::isInstance)
                        .map(item -> (Map<String, Object>) item)
                        .toList();
            }
        }
        return List.of();
    }

    private OverviewTopologyVO.NodeVO node(String id, String type, String label, String status, Map<String, Object> payload) {
        OverviewTopologyVO.NodeVO node = new OverviewTopologyVO.NodeVO();
        node.setId(id);
        node.setType(type);
        node.setLabel(label);
        node.setStatus(status);
        node.setPayload(payload);
        return node;
    }

    private OverviewTopologyVO.EdgeVO edge(String source, String target, String status, String label) {
        OverviewTopologyVO.EdgeVO edge = new OverviewTopologyVO.EdgeVO();
        edge.setSource(source);
        edge.setTarget(target);
        edge.setStatus(status);
        edge.setLabel(label);
        return edge;
    }

    private Map<String, Object> mapOf(Object... values) {
        Map<String, Object> map = new HashMap<>();
        List<Object> items = new ArrayList<>(Arrays.asList(values));
        for (int index = 0; index + 1 < items.size(); index += 2) {
            map.put(String.valueOf(items.get(index)), items.get(index + 1));
        }
        return map;
    }

    private static final class PhysicalChainGroup {
        private String groupId;
        private String label;
        private String endpoint;
        private String blockchainProduct;
        private String subtype;
        private String status;
        private int tpbtaCount;
        private List<DomainBindingView> domains = new ArrayList<>();
    }

    private static final class DomainBindingView {
        private String domain;
        private String blockchainId;
        private String alias;
        private boolean tpbtaRegistered;
        private String ptcServiceId;
    }
}
