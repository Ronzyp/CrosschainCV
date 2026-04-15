package com.demo.relayer.model.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
public class MessageTraceVO {

    private String messageKey;
    private String messageId;
    private String ucpId;
    private String overallStatus;
    private Long totalDurationMs;
    private ChainSideVO source = new ChainSideVO();
    private RelayerCaptureVO relayerCapture = new RelayerCaptureVO();
    private ProofVO proof = new ProofVO();
    private PtcVO ptc = new PtcVO();
    private TargetVO target = new TargetVO();
    private List<StageVO> stages = new ArrayList<>();

    @Data
    public static class ChainSideVO {
        private String domain;
        private String blockchainId;
        private String txHash;
        private Long blockHeight;
        private Object receipt;
        private Object eventSummary;
        private String senderContract;
        private String receiverContract;
    }

    @Data
    public static class RelayerCaptureVO {
        private String capturedAt;
        private List<String> capturedMaterials = new ArrayList<>();
        private String parsedUcpId;
        private String relayerAction;
    }

    @Data
    public static class ProofVO {
        private String status;
        private Long durationMs;
        private Object materials;
        private Object unifiedProof;
    }

    @Data
    public static class PtcVO {
        private String serviceId;
        private String status;
        private Long durationMs;
        private Long verifyAnchorVersion;
        private Object response;
        private Integer threshold;
        private Integer achievedWeight;
        private List<Map<String, Object>> committeeNodes = new ArrayList<>();
    }

    @Data
    public static class TargetVO {
        private String domain;
        private String blockchainId;
        private String txHash;
        private Object receipt;
        private String finalStatus;
    }

    @Data
    public static class StageVO {
        private String code;
        private String name;
        private Integer order;
        private String status;
        private Long durationMs;
        private String startedAt;
        private String endedAt;
        private String relayerAction;
        private String errorMessage;
        private Map<String, Object> detail;
        /** 原始协议数据：来自 ucp_pool / auth_msg_pool / sdp_msg_pool 三表关联 */
        private Map<String, Object> rawData;
    }
}
