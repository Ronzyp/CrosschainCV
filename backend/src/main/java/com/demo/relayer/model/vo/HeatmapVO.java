package com.demo.relayer.model.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class HeatmapVO {

    private String level;
    private String dataOrigin;
    private Long totalMessages = 0L;
    private String latestTime;
    @JsonProperty("xAxis")
    private List<String> xAxis = new ArrayList<>();
    @JsonProperty("yAxis")
    private List<String> yAxis = new ArrayList<>();
    private List<CellVO> matrix = new ArrayList<>();
    private SankeyVO sankey = new SankeyVO();

    @Data
    public static class CellVO {
        private String source;
        private String target;
        private Long count;
        private Double successRate;
        private Double avgLatencyMs;
        private String latestTime;
        private String sourceChain;
        private String targetChain;
        private List<String> appPairs = new ArrayList<>();
        private List<DetailVO> details = new ArrayList<>();
    }

    @Data
    public static class DetailVO {
        private String source;
        private String target;
        private String sourceChain;
        private String targetChain;
        private String sourceDomain;
        private String targetDomain;
        private String sourceApp;
        private String targetApp;
        private String viaDomains;
        private Long count;
        private Double successRate;
        private Double avgLatencyMs;
        private String latestTime;
        private String note;
    }

    @Data
    public static class SankeyVO {
        private List<NodeVO> nodes = new ArrayList<>();
        private List<LinkVO> links = new ArrayList<>();
    }

    @Data
    public static class NodeVO {
        private String name;
    }

    @Data
    public static class LinkVO {
        private String source;
        private String target;
        private Long value;
    }
}
