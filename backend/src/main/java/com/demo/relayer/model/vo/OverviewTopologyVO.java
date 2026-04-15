package com.demo.relayer.model.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
public class OverviewTopologyVO {

    private List<NodeVO> nodes = new ArrayList<>();
    private List<EdgeVO> edges = new ArrayList<>();
    private MetaVO meta = new MetaVO();
    private PayloadVO payload = new PayloadVO();

    @Data
    public static class NodeVO {
        private String id;
        private String type;
        private String label;
        private String status;
        private Map<String, Object> payload;
    }

    @Data
    public static class EdgeVO {
        private String source;
        private String target;
        private String status;
        private String label;
    }

    @Data
    public static class MetaVO {
        private boolean channelReady;
        private boolean btaReady;
        private boolean tpbtaReady;
    }

    @Data
    public static class PayloadVO {
        private List<FlowVO> flows = new ArrayList<>();
    }

    @Data
    public static class FlowVO {
        private String id;
        private String messageId;
        private String ucpId;
        private String sourceDomainId;
        private String sourceChainId;
        private String targetDomainId;
        private String targetChainId;
        private String currentPool;
        private String currentStage;
        private String status;
        private Long latencyMs;
        private String startedAt;
        private String committeeNodeId;
        private String sourceTxHash;
        private String targetTxHash;
        private String proofId;
        private String authMsgId;
        private String sdpId;
        private String remark;
    }
}
