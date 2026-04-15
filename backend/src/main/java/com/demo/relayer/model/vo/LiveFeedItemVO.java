package com.demo.relayer.model.vo;

import lombok.Data;

@Data
public class LiveFeedItemVO {

    private String messageKey;
    private String messageId;
    private String ucpId;
    private String sourceDomain;
    private String targetDomain;
    private String currentStage;
    private String status;
    private Long durationMs;
    private Boolean enteredTargetExecution;
    private String sourceTxHash;
    private String targetTxHash;
    private String firstSeenAt;
}
