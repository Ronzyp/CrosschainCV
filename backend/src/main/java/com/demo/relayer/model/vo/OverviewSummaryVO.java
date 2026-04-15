package com.demo.relayer.model.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class OverviewSummaryVO {

    private Integer publicChainCount = 0;
    private Integer consortiumChainCount = 0;
    private Integer pluginCount = 0;
    private Integer domainCount = 0;
    private Long messageTotal = 0L;
    private Long successCount = 0L;
    private Long processingCount = 0L;
    private Long failedCount = 0L;
    private Double currentTps = 0D;
    private Double avgLatencyMs = 0D;
    private Long activeUcpCount = 0L;
    private ComponentStatusVO componentStatus = new ComponentStatusVO();
    private List<ComponentGroupVO> componentGroups = new ArrayList<>();

    @Data
    public static class ComponentStatusVO {
        private String relayer = "UNKNOWN";
        private String pluginServer = "UNKNOWN";
        private String localChain = "UNKNOWN";
        private String ptc = "UNKNOWN";
    }

    @Data
    public static class ComponentGroupVO {
        private String key;
        private String label;
        private List<ComponentInstanceVO> instances = new ArrayList<>();
    }

    @Data
    public static class ComponentInstanceVO {
        private String id;
        private String name;
        private String status;
        private String detail;
    }
}
