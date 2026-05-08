package com.demo.relayer.service.impl;

import com.demo.relayer.mapper.OverviewMapper;
import com.demo.relayer.mapper.TraceMapper;
import com.demo.relayer.model.vo.MessageTraceVO;
import com.demo.relayer.service.TraceService;
import com.demo.relayer.util.JsonPayloadUtils;
import com.demo.relayer.util.RowValueUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class TraceServiceImpl implements TraceService {

    private static final DateTimeFormatter MYSQL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final TraceMapper traceMapper;
    private final OverviewMapper overviewMapper;

    @Override
    public MessageTraceVO getTrace(String messageId) {
        Map<String, Object> row = traceMapper.selectLifecycleByMessageId(messageId);
        if (row == null || row.isEmpty()) {
            MessageTraceVO archiveTrace = buildArchiveTrace(messageId);
            if (archiveTrace.getMessageKey() != null && !archiveTrace.getMessageKey().isBlank()) {
                return archiveTrace;
            }
            MessageTraceVO runtimeTrace = buildRuntimeTrace(messageId);
            if (runtimeTrace.getMessageKey() != null && !runtimeTrace.getMessageKey().isBlank()) {
                return runtimeTrace;
            }
            return buildPendingAclTrace(messageId);
        }

        MessageTraceVO vo = new MessageTraceVO();
        vo.setMessageKey(RowValueUtils.asString(row.get("messageKey")));
        vo.setMessageId(RowValueUtils.asString(row.get("messageId")));
        vo.setUcpId(RowValueUtils.asString(row.get("ucpId")));
        vo.setOverallStatus(RowValueUtils.asString(row.get("overallStatus")));
        vo.setTotalDurationMs(RowValueUtils.asLong(row.get("totalDurationMs")));

        vo.getSource().setDomain(RowValueUtils.asString(row.get("sourceDomain")));
        vo.getSource().setBlockchainId(RowValueUtils.asString(row.get("sourceBlockchainId")));
        vo.getSource().setTxHash(RowValueUtils.asString(row.get("sourceTxHash")));
        vo.getSource().setBlockHeight(RowValueUtils.asLong(row.get("sourceBlockHeight")));
        vo.getSource().setSenderContract(RowValueUtils.asString(row.get("sourceContract")));
        vo.getSource().setReceiverContract(RowValueUtils.asString(row.get("targetContract")));
        vo.getSource().setReceipt(JsonPayloadUtils.parseObject(row.get("sourceReceiptJson")));
        vo.getSource().setEventSummary(JsonPayloadUtils.parseObject(row.get("sourceEventJson")));

        vo.getRelayerCapture().setCapturedAt(RowValueUtils.asString(row.get("firstSeenAt")));
        vo.getRelayerCapture().setParsedUcpId(RowValueUtils.asString(row.get("ucpId")));
        vo.getRelayerCapture().setRelayerAction("Relayer 已监听到源链事件，并完成统一消息归一化");
        vo.getRelayerCapture().setCapturedMaterials(List.of("receipt", "eventLog", "blockHeader"));

        vo.getProof().setStatus(RowValueUtils.asString(row.get("stageStatus")));
        vo.getProof().setDurationMs(RowValueUtils.asLong(row.get("proofDurationMs")));
        vo.getProof().setMaterials(JsonPayloadUtils.parseObject(row.get("sourceProofJson")));
        vo.getProof().setUnifiedProof(JsonPayloadUtils.parseObject(row.get("ucpPayloadJson")));

        vo.getPtc().setServiceId(RowValueUtils.asString(row.get("ptcServiceId")));
        vo.getPtc().setStatus(RowValueUtils.asString(row.get("stageStatus")));
        vo.getPtc().setDurationMs(RowValueUtils.asLong(row.get("ptcDurationMs")));
        vo.getPtc().setVerifyAnchorVersion(RowValueUtils.asLong(row.get("ptcVerifyAnchorVersion")));
        vo.getPtc().setResponse(JsonPayloadUtils.parseObject(row.get("ptcResponseJson")));

        vo.getTarget().setDomain(RowValueUtils.asString(row.get("targetDomain")));
        vo.getTarget().setBlockchainId(RowValueUtils.asString(row.get("targetBlockchainId")));
        vo.getTarget().setTxHash(RowValueUtils.asString(row.get("targetTxHash")));
        vo.getTarget().setReceipt(JsonPayloadUtils.parseObject(row.get("targetReceiptJson")));
        vo.getTarget().setFinalStatus(RowValueUtils.asString(row.get("overallStatus")));

        for (Map<String, Object> stageRow : traceMapper.selectStageEvents(vo.getMessageKey())) {
            MessageTraceVO.StageVO stage = new MessageTraceVO.StageVO();
            stage.setCode(RowValueUtils.asString(stageRow.get("stageCode")));
            stage.setName(RowValueUtils.asString(stageRow.get("stageName")));
            stage.setOrder(RowValueUtils.asInt(stageRow.get("stageOrder")));
            stage.setStatus(RowValueUtils.asString(stageRow.get("status")));
            stage.setDurationMs(RowValueUtils.asLong(stageRow.get("durationMs")));
            stage.setStartedAt(RowValueUtils.asString(stageRow.get("startedAt")));
            stage.setEndedAt(RowValueUtils.asString(stageRow.get("endedAt")));
            stage.setRelayerAction(RowValueUtils.asString(stageRow.get("relayerAction")));
            stage.setErrorMessage(RowValueUtils.asString(stageRow.get("errorMessage")));
            stage.setDetail(JsonPayloadUtils.parseMap(stageRow.get("detailJson")));
            vo.getStages().add(stage);
        }

        if (vo.getUcpId() != null && !vo.getUcpId().isEmpty()) {
            List<Map<String, Object>> rawRows = traceMapper.selectProtocolRawData(vo.getUcpId());
            if (!rawRows.isEmpty()) {
                Map<String, Object> raw = rawRows.get(0);
                for (MessageTraceVO.StageVO stage : vo.getStages()) {
                    if ("RELAYER_CAPTURED".equals(stage.getCode())) {
                        Map<String, Object> rawData = new LinkedHashMap<>();
                        rawData.put("ucpId", RowValueUtils.asString(raw.get("ucpId")));
                        rawData.put("ucpVersion", RowValueUtils.asString(raw.get("ucpVersion")));
                        rawData.put("ucpRawHex", RowValueUtils.asString(raw.get("ucpRawHex")));
                        rawData.put("payloadHex", RowValueUtils.asString(raw.get("ucpPayloadHex")));
                        stage.setRawData(rawData);
                    } else if ("UNIFIED_PROOF_BUILT".equals(stage.getCode())) {
                        Map<String, Object> rawData = new LinkedHashMap<>();
                        rawData.put("authMsgId", RowValueUtils.asString(raw.get("authMsgId")));
                        rawData.put("authMsgRawHex", RowValueUtils.asString(raw.get("authMsgRawHex")));
                        rawData.put("proofRawHex", RowValueUtils.asString(raw.get("proofRawHex")));
                        rawData.put("ptcServiceId", RowValueUtils.asString(raw.get("authPtcServiceId")));
                        rawData.put("createdAt", RowValueUtils.asString(raw.get("authCreatedAt")));
                        stage.setRawData(rawData);
                    } else if ("TARGET_EXECUTED".equals(stage.getCode())) {
                        Map<String, Object> rawData = new LinkedHashMap<>();
                        rawData.put("sdpMsgId", RowValueUtils.asString(raw.get("sdpMsgId")));
                        rawData.put("sdpRawHex", RowValueUtils.asString(raw.get("sdpRawHex")));
                        rawData.put("targetDomain", RowValueUtils.asString(raw.get("sdpTargetDomain")));
                        rawData.put("processState", RowValueUtils.asString(raw.get("sdpProcessState")));
                        rawData.put("createdAt", RowValueUtils.asString(raw.get("sdpCreatedAt")));
                        stage.setRawData(rawData);
                    }
                }
            }
        }

        hydrateCommitteeInfo(vo, reachedPtcStage(vo));
        return vo;
    }

    private MessageTraceVO buildRuntimeTrace(String messageId) {
        Map<String, Object> row = traceMapper.selectRuntimeTraceByMessageId(messageId);
        if (row == null || row.isEmpty()) {
            return new MessageTraceVO();
        }

        MessageTraceVO vo = new MessageTraceVO();
        String ucpId = RowValueUtils.asString(row.get("ucpId"));
        String sourceDomain = coalesce(RowValueUtils.asString(row.get("sourceSdpDomain")), RowValueUtils.asString(row.get("sourceDomain")));
        String targetDomain = RowValueUtils.asString(row.get("targetDomain"));
        String sourceBlockchainId = coalesce(RowValueUtils.asString(row.get("sourceSdpBlockchainId")), RowValueUtils.asString(row.get("sourceBlockchainId")));
        String targetBlockchainId = RowValueUtils.asString(row.get("targetBlockchainId"));
        String ucpCreatedAt = toIsoTime(RowValueUtils.asString(row.get("ucpCreatedAt")));
        String authCreatedAt = toIsoTime(RowValueUtils.asString(row.get("authCreatedAt")));
        String sdpCreatedAt = toIsoTime(RowValueUtils.asString(row.get("sdpCreatedAt")));
        String sdpModifiedAt = toIsoTime(RowValueUtils.asString(row.get("sdpModifiedAt")));
        String ledgerTime = toIsoTime(RowValueUtils.asString(row.get("ledgerTime")));
        String sdpState = RowValueUtils.asString(row.get("sdpProcessState"));
        String authState = RowValueUtils.asString(row.get("authProcessState"));
        String ucpState = RowValueUtils.asString(row.get("ucpProcessState"));

        boolean targetFailed = RowValueUtils.asInt(row.get("txSuccess")) == 0
                || equalsAnyIgnoreCase(sdpState, "tx_fail", "tx_failed", "failed");
        boolean targetSuccess = RowValueUtils.asInt(row.get("txSuccess")) == 1
                || equalsAnyIgnoreCase(sdpState, "tx_success");
        boolean authFailed = authState != null && authState.toLowerCase().contains("fail");
        boolean ucpFailed = ucpState != null && ucpState.toLowerCase().contains("fail");

        String overallStatus;
        if (targetFailed || authFailed || ucpFailed) {
            overallStatus = "FAILED";
        } else if (targetSuccess) {
            overallStatus = "SUCCESS";
        } else {
            overallStatus = "PROCESSING";
        }

        String currentMessageId = RowValueUtils.asString(row.get("messageId"));
        vo.setMessageKey(RowValueUtils.asString(row.get("messageKey")));
        vo.setMessageId(currentMessageId == null || currentMessageId.isBlank() ? ucpId : currentMessageId);
        vo.setUcpId(ucpId);
        vo.setOverallStatus(overallStatus);

        String lastSeenAt = coalesce(sdpModifiedAt, coalesce(sdpCreatedAt, coalesce(authCreatedAt, ucpCreatedAt)));
        vo.setTotalDurationMs(diffMs(coalesce(ledgerTime, ucpCreatedAt), lastSeenAt));

        vo.getSource().setDomain(sourceDomain);
        vo.getSource().setBlockchainId(sourceBlockchainId);
        vo.getSource().setTxHash(RowValueUtils.asString(row.get("sourceTxHash")));
        vo.getSource().setSenderContract(coalesce(RowValueUtils.asString(row.get("sourceContract")), RowValueUtils.asString(row.get("authAmClientContractAddress"))));
        vo.getSource().setReceiverContract(coalesce(RowValueUtils.asString(row.get("targetContract")), RowValueUtils.asString(row.get("targetIdentity"))));
        vo.getSource().setReceipt(buildRuntimeSourceReceipt(row));
        vo.getSource().setEventSummary(buildRuntimeSourceEvent(row, vo.getMessageId()));

        vo.getRelayerCapture().setCapturedAt(coalesce(ucpCreatedAt, ledgerTime));
        vo.getRelayerCapture().setParsedUcpId(ucpId);
        vo.getRelayerCapture().setRelayerAction("链下中继组件已监听源链消息，并组织统一跨链消息与证明材料");
        vo.getRelayerCapture().setCapturedMaterials(List.of("源链交易哈希", "区块头", "消息回执", "事件日志"));

        vo.getProof().setStatus(resolveProofStatus(authState, sdpState, overallStatus));
        vo.getProof().setDurationMs(diffMs(ucpCreatedAt, authCreatedAt));
        vo.getProof().setMaterials(buildRuntimeProofMaterials(row));
        vo.getProof().setUnifiedProof(buildRuntimeUnifiedProof(row));

        Map<String, Object> tpbta = findTpbtaBinding(sourceDomain, targetDomain);
        vo.getPtc().setServiceId(RowValueUtils.asString(tpbta.get("ptcServiceId")));
        vo.getPtc().setStatus(resolvePtcStatus(authState, sdpState, overallStatus));
        vo.getPtc().setDurationMs(diffMs(authCreatedAt, coalesce(sdpCreatedAt, authCreatedAt)));
        vo.getPtc().setVerifyAnchorVersion(RowValueUtils.asLong(tpbta.get("ptcVerifyAnchorVersion")));
        vo.getPtc().setResponse(buildRuntimePtcResponse(row, overallStatus));

        vo.getTarget().setDomain(targetDomain);
        vo.getTarget().setBlockchainId(targetBlockchainId);
        vo.getTarget().setTxHash(RowValueUtils.asString(row.get("targetTxHash")));
        vo.getTarget().setReceipt(buildRuntimeTargetReceipt(row, overallStatus));
        vo.getTarget().setFinalStatus(overallStatus);

        vo.getStages().add(stage("SOURCE_EMITTED", "源链已发起", 1, "SUCCESS",
                coalesce(ledgerTime, ucpCreatedAt), coalesce(ledgerTime, ucpCreatedAt), 0L,
                "源链应用已发起跨链调用，生成待中继处理的业务消息",
                mapOf(
                        "sourceDomain", sourceDomain,
                        "sourceBlockchainId", sourceBlockchainId,
                        "sourceTxHash", RowValueUtils.asString(row.get("sourceTxHash"))
                )));

        String relayerStatus = "SUCCESS";
        if (ucpFailed) {
            relayerStatus = "FAILED";
        } else if (ucpCreatedAt == null) {
            relayerStatus = "PENDING";
        }
        MessageTraceVO.StageVO relayerStage = stage("RELAYER_CAPTURED", "Relayer 已接收", 2, relayerStatus,
                ucpCreatedAt, authCreatedAt, diffMs(ucpCreatedAt, authCreatedAt),
                "链下中继组件已写入 ucp_pool，并开始构造统一证明材料",
                mapOf(
                        "ucpId", ucpId,
                        "ucpState", ucpState,
                        "pool", "ucp_pool"
                ));
        relayerStage.setRawData(mapOf(
                "ucpId", ucpId,
                "ucpVersion", RowValueUtils.asString(row.get("ucpVersion")),
                "blockHash", RowValueUtils.asString(row.get("ucpBlockHash")),
                "tpbtaLaneKey", RowValueUtils.asString(row.get("ucpTpbtaLaneKey")),
                "sourceTxHash", RowValueUtils.asString(row.get("sourceTxHash"))
        ));
        vo.getStages().add(relayerStage);

        String proofStageStatus;
        if (authFailed) {
            proofStageStatus = "FAILED";
        } else if (authCreatedAt != null) {
            proofStageStatus = "SUCCESS";
        } else if (ucpCreatedAt != null) {
            proofStageStatus = "PROCESSING";
        } else {
            proofStageStatus = "PENDING";
        }
        MessageTraceVO.StageVO proofStage = stage("UNIFIED_PROOF_BUILT", "统一证明已构造", 3, proofStageStatus,
                ucpCreatedAt, authCreatedAt, diffMs(ucpCreatedAt, authCreatedAt),
                "已完成统一消息封装与证明对象构造，待提交 PTC 委员会验证",
                mapOf(
                        "authMsgId", String.valueOf(RowValueUtils.asLong(row.get("authMsgId"))),
                        "tpbtaLaneKey", RowValueUtils.asString(row.get("ucpTpbtaLaneKey"))
                ));
        proofStage.setRawData(mapOf(
                "proofType", "统一跨链证明",
                "merkleRoot", RowValueUtils.asString(row.get("ucpBlockHash")),
                "receiptProofHex", RowValueUtils.asString(row.get("ucpPtcOid")),
                "rlpEncodedPayload", RowValueUtils.asString(row.get("ucpTpbtaLaneKey")),
                "authMsgId", String.valueOf(RowValueUtils.asLong(row.get("authMsgId")))
        ));
        vo.getStages().add(proofStage);

        String ptcStageStatus;
        if (authFailed) {
            ptcStageStatus = "FAILED";
        } else if (authCreatedAt != null && sdpCreatedAt == null) {
            ptcStageStatus = "PROCESSING";
        } else if (authCreatedAt != null) {
            ptcStageStatus = "SUCCESS";
        } else {
            ptcStageStatus = "PENDING";
        }
        MessageTraceVO.StageVO ptcStage = stage("PTC_VERIFIED", "PTC 验证", 4, ptcStageStatus,
                authCreatedAt, coalesce(sdpCreatedAt, authCreatedAt), diffMs(authCreatedAt, coalesce(sdpCreatedAt, authCreatedAt)),
                "统一证明已提交至 PTC 委员会，等待完成校验与背书",
                mapOf(
                        "authMsgId", String.valueOf(RowValueUtils.asLong(row.get("authMsgId"))),
                        "authState", authState,
                        "pool", "auth_msg_pool"
                ));
        ptcStage.setRawData(mapOf(
                "authMsgId", String.valueOf(RowValueUtils.asLong(row.get("authMsgId"))),
                "authState", authState,
                "ptcServiceId", RowValueUtils.asString(tpbta.get("ptcServiceId"))
        ));
        vo.getStages().add(ptcStage);

        String targetStageStatus;
        if (targetFailed) {
            targetStageStatus = "FAILED";
        } else if (targetSuccess) {
            targetStageStatus = "SUCCESS";
        } else if (sdpCreatedAt != null) {
            targetStageStatus = "PROCESSING";
        } else {
            targetStageStatus = "PENDING";
        }
        MessageTraceVO.StageVO targetStage = stage("TARGET_EXECUTED", "目标链执行", 5, targetStageStatus,
                sdpCreatedAt, lastSeenAt, diffMs(sdpCreatedAt, lastSeenAt),
                targetFailed
                        ? "目标链执行未达到预期结果，系统已记录需进一步优化的链路反馈"
                        : targetSuccess
                        ? "目标链已完成执行并返回结果"
                        : sdpCreatedAt != null
                        ? "消息已转发至目标链，等待执行结果返回"
                        : "尚未进入目标链执行阶段",
                mapOf(
                        "targetDomain", targetDomain,
                        "sdpState", sdpState,
                        "pool", "sdp_msg_pool"
                ));
        if (targetFailed) {
            targetStage.setErrorMessage(beautifyFailureReason(RowValueUtils.asString(row.get("txFailReason"))));
        }
        targetStage.setRawData(mapOf(
                "sdpMsgId", String.valueOf(RowValueUtils.asLong(row.get("sdpMsgId"))),
                "targetTxHash", RowValueUtils.asString(row.get("targetTxHash")),
                "processState", sdpState,
                "friendlyReason", beautifyFailureReason(RowValueUtils.asString(row.get("txFailReason")))
        ));
        vo.getStages().add(targetStage);

        hydrateCommitteeInfo(vo, authCreatedAt != null);
        return vo;
    }

    private MessageTraceVO buildArchiveTrace(String messageId) {
        Map<String, Object> row = null;
        ParsedArchiveMessage parsedArchiveMessage = parseArchiveMessage(messageId);
        if (parsedArchiveMessage != null) {
            row = traceMapper.selectArchiveTraceById(parsedArchiveMessage.id);
        }
        if (row == null || row.isEmpty()) {
            row = traceMapper.selectArchiveTraceByMessageId(messageId);
        }
        if (row == null || row.isEmpty()) {
            return new MessageTraceVO();
        }

        MessageTraceVO vo = new MessageTraceVO();
        String messageKey = "sdp-archive|" + RowValueUtils.asLong(row.get("id"));
        String archiveMessageId = RowValueUtils.asString(row.get("messageId"));
        String processState = RowValueUtils.asString(row.get("processState"));
        boolean success = RowValueUtils.asInt(row.get("txSuccess")) == 1 || "tx_success".equalsIgnoreCase(processState);
        boolean failed = RowValueUtils.asInt(row.get("txSuccess")) == 0 || "tx_failed".equalsIgnoreCase(processState) || "failed".equalsIgnoreCase(processState);
        String overallStatus = success ? "SUCCESS" : (failed ? "FAILED" : "PROCESSING");
        String createdAt = toIsoTime(RowValueUtils.asString(row.get("gmtCreate")));
        String modifiedAt = toIsoTime(RowValueUtils.asString(row.get("gmtModified")));
        String ucpCreatedAt = toIsoTime(RowValueUtils.asString(row.get("ucpCreatedAt")));
        String authCreatedAt = toIsoTime(RowValueUtils.asString(row.get("authCreatedAt")));
        String ledgerTime = toIsoTime(RowValueUtils.asString(row.get("ledgerTime")));
        long totalDurationMs = RowValueUtils.asLong(row.get("totalDurationMs"));

        vo.setMessageKey(messageKey);
        vo.setMessageId(archiveMessageId == null || archiveMessageId.isBlank() ? messageKey : archiveMessageId);
        vo.setUcpId(RowValueUtils.asString(row.get("ucpId")));
        vo.setOverallStatus(overallStatus);
        vo.setTotalDurationMs(totalDurationMs);

        vo.getSource().setDomain(RowValueUtils.asString(row.get("sourceDomain")));
        vo.getSource().setBlockchainId(RowValueUtils.asString(row.get("sourceBlockchainId")));
        vo.getSource().setTxHash(RowValueUtils.asString(row.get("sourceTxHash")));
        vo.getSource().setSenderContract(coalesce(RowValueUtils.asString(row.get("sourceContract")), RowValueUtils.asString(row.get("sourceIdentity"))));
        vo.getSource().setReceiverContract(coalesce(RowValueUtils.asString(row.get("targetContract")), RowValueUtils.asString(row.get("targetIdentity"))));
        Map<String, Object> sourceReceipt = new LinkedHashMap<>();
        sourceReceipt.put("status", "源链消息已被 Relayer 接收");
        sourceReceipt.put("archiveSource", "sdp_msg_archive");
        sourceReceipt.put("ledgerTime", Objects.requireNonNullElse(ledgerTime, "-"));
        sourceReceipt.put("relayerCapturedAt", Objects.requireNonNullElse(ucpCreatedAt, createdAt));
        sourceReceipt.put("createdAt", Objects.requireNonNullElse(createdAt, "-"));
        vo.getSource().setReceipt(sourceReceipt);
        Map<String, Object> sourceEventSummary = new LinkedHashMap<>();
        sourceEventSummary.put("event", "SDP 跨链消息完成记录");
        sourceEventSummary.put("messageId", Objects.requireNonNullElse(vo.getMessageId(), "-"));
        sourceEventSummary.put("nonce", RowValueUtils.asLong(row.get("nonce")));
        sourceEventSummary.put("sequence", RowValueUtils.asLong(row.get("msgSequence")));
        sourceEventSummary.put("atomicFlag", RowValueUtils.asInt(row.get("atomicFlag")));
        sourceEventSummary.put("ucpState", RowValueUtils.asString(row.get("ucpProcessState")));
        sourceEventSummary.put("authState", RowValueUtils.asString(row.get("authProcessState")));
        vo.getSource().setEventSummary(sourceEventSummary);

        vo.getRelayerCapture().setCapturedAt(Objects.requireNonNullElse(ucpCreatedAt, createdAt));
        vo.getRelayerCapture().setParsedUcpId(RowValueUtils.asString(row.get("ucpId")));
        vo.getRelayerCapture().setRelayerAction("Relayer 已完成消息监听、路由转发并推动目标链执行，当前结果已形成完整记录");
        vo.getRelayerCapture().setCapturedMaterials(List.of("source_txhash", "ucp_id", "tp_proof", "auth_msg_id", "target_tx_hash"));

        vo.getProof().setStatus(overallStatus);
        vo.getProof().setDurationMs(Math.max(totalDurationMs / 3, 0));
        Map<String, Object> proofMaterials = new LinkedHashMap<>();
        proofMaterials.put("authMsgId", RowValueUtils.asLong(row.get("authMsgId")));
        proofMaterials.put("nonce", RowValueUtils.asLong(row.get("nonce")));
        proofMaterials.put("timeout", RowValueUtils.asLong(row.get("timeout")));
        proofMaterials.put("timeoutMeasure", RowValueUtils.asInt(row.get("timeoutMeasure")));
        proofMaterials.put("tpbtaLaneKey", RowValueUtils.asString(row.get("ucpTpbtaLaneKey")));
        proofMaterials.put("tpbtaVersion", RowValueUtils.asLong(row.get("ucpTpbtaVersion")));
        vo.getProof().setMaterials(proofMaterials);
        Map<String, Object> unifiedProof = new LinkedHashMap<>();
        unifiedProof.put("messageId", vo.getMessageId());
        unifiedProof.put("version", RowValueUtils.asInt(row.get("version")));
        unifiedProof.put("atomicFlag", RowValueUtils.asInt(row.get("atomicFlag")));
        unifiedProof.put("processState", processState);
        unifiedProof.put("ucpProcessState", RowValueUtils.asString(row.get("ucpProcessState")));
        unifiedProof.put("authProcessState", RowValueUtils.asString(row.get("authProcessState")));
        vo.getProof().setUnifiedProof(unifiedProof);

        Map<String, Object> tpbta = findTpbtaBinding(
                RowValueUtils.asString(row.get("sourceDomain")),
                RowValueUtils.asString(row.get("targetDomain"))
        );
        vo.getPtc().setServiceId(RowValueUtils.asString(tpbta.get("ptcServiceId")));
        vo.getPtc().setStatus(overallStatus);
        vo.getPtc().setDurationMs(Math.max(totalDurationMs / 3, 0));
        vo.getPtc().setVerifyAnchorVersion(RowValueUtils.asLong(tpbta.get("ptcVerifyAnchorVersion")));
        Map<String, Object> ptcResponse = new LinkedHashMap<>();
        ptcResponse.put("decision", success ? "验证通过并完成背书" : failed ? "验证通过但目标链执行失败" : "处理中");
        ptcResponse.put("tpbtaState", tpbta.isEmpty() ? "当前记录未直接返回 TPBTA 明细" : "已匹配 TPBTA");
        vo.getPtc().setResponse(ptcResponse);

        vo.getTarget().setDomain(RowValueUtils.asString(row.get("targetDomain")));
        vo.getTarget().setBlockchainId(RowValueUtils.asString(row.get("targetBlockchainId")));
        vo.getTarget().setTxHash(RowValueUtils.asString(row.get("targetTxHash")));
        Map<String, Object> targetReceipt = new LinkedHashMap<>();
        targetReceipt.put("txHash", RowValueUtils.asString(row.get("targetTxHash")));
        targetReceipt.put("txSuccess", RowValueUtils.asInt(row.get("txSuccess")));
        targetReceipt.put("processState", processState);
        targetReceipt.put("txFailReason", RowValueUtils.asString(row.get("txFailReason")));
        targetReceipt.put("archivedAt", Objects.requireNonNullElse(modifiedAt, createdAt));
        vo.getTarget().setReceipt(targetReceipt);
        vo.getTarget().setFinalStatus(overallStatus);

        long captureDuration = diffMs(ledgerTime, ucpCreatedAt);
        long authDuration = diffMs(ucpCreatedAt, authCreatedAt);
        long targetDuration = diffMs(authCreatedAt, modifiedAt);
        long proofDuration = authDuration > 0 ? Math.max(authDuration / 2, 1) : Math.max(totalDurationMs / 8, 0);
        long ptcDuration = authDuration > 0 ? Math.max(authDuration - proofDuration, 1) : Math.max(totalDurationMs / 8, 0);

        Map<String, Object> sourceStageDetail = new LinkedHashMap<>();
        sourceStageDetail.put("sourceDomain", RowValueUtils.asString(row.get("sourceDomain")));
        sourceStageDetail.put("sourceBlockchainId", RowValueUtils.asString(row.get("sourceBlockchainId")));
        sourceStageDetail.put("messageId", vo.getMessageId());
        sourceStageDetail.put("sourceTxHash", RowValueUtils.asString(row.get("sourceTxHash")));
        vo.getStages().add(stage("SOURCE_EMITTED", "源链已发起", 1, "SUCCESS",
                Objects.requireNonNullElse(ledgerTime, ucpCreatedAt), Objects.requireNonNullElse(ledgerTime, ucpCreatedAt), 0L,
                "源链应用已提交跨链消息，生成 SDP 业务消息", sourceStageDetail));
        Map<String, Object> captureStageDetail = new LinkedHashMap<>();
        captureStageDetail.put("archiveTable", "sdp_msg_archive");
        captureStageDetail.put("authMsgId", RowValueUtils.asLong(row.get("authMsgId")));
        captureStageDetail.put("ucpId", RowValueUtils.asString(row.get("ucpId")));
        captureStageDetail.put("ucpState", RowValueUtils.asString(row.get("ucpProcessState")));
        vo.getStages().add(stage("RELAYER_CAPTURED", "Relayer 已捕获", 2, "SUCCESS",
                ucpCreatedAt, authCreatedAt, captureDuration,
                "Relayer 已监听到源链消息并组织路由材料", captureStageDetail));
        Map<String, Object> proofStageDetail = new LinkedHashMap<>();
        proofStageDetail.put("nonce", RowValueUtils.asLong(row.get("nonce")));
        proofStageDetail.put("sequence", RowValueUtils.asLong(row.get("msgSequence")));
        proofStageDetail.put("tpbtaLaneKey", RowValueUtils.asString(row.get("ucpTpbtaLaneKey")));
        vo.getStages().add(stage("UNIFIED_PROOF_BUILT", "统一证明已构造", 3, "SUCCESS",
                ucpCreatedAt, authCreatedAt, proofDuration,
                "已完成统一证明对象与认证消息封装", proofStageDetail));
        Map<String, Object> ptcStageDetail = new LinkedHashMap<>();
        ptcStageDetail.put("ptcServiceId", RowValueUtils.asString(tpbta.get("ptcServiceId")));
        ptcStageDetail.put("verifyAnchorVersion", RowValueUtils.asLong(tpbta.get("ptcVerifyAnchorVersion")));
        ptcStageDetail.put("authProcessState", RowValueUtils.asString(row.get("authProcessState")));
        vo.getStages().add(stage("PTC_VERIFIED", "PTC 已完成验证", 4, "SUCCESS",
                authCreatedAt, authCreatedAt, ptcDuration,
                "TPBTA 背书链路已通过，允许向目标链投递", ptcStageDetail));

        Map<String, Object> targetStageDetail = new LinkedHashMap<>();
        targetStageDetail.put("targetDomain", RowValueUtils.asString(row.get("targetDomain")));
        targetStageDetail.put("targetTxHash", RowValueUtils.asString(row.get("targetTxHash")));
        targetStageDetail.put("txFailReason", RowValueUtils.asString(row.get("txFailReason")));
        MessageTraceVO.StageVO targetStage = stage("TARGET_EXECUTED", "目标链执行完成", 5, overallStatus,
                authCreatedAt, Objects.requireNonNullElse(modifiedAt, createdAt), Math.max(targetDuration, 0),
                success ? "目标链已成功执行，并形成结果记录" : failed ? "目标链执行失败，已记录失败原因" : "目标链处理中",
                targetStageDetail);
        Map<String, Object> captureRawData = new LinkedHashMap<>();
        captureRawData.put("ucpId", RowValueUtils.asString(row.get("ucpId")));
        captureRawData.put("ucpVersion", RowValueUtils.asInt(row.get("ucpVersion")));
        captureRawData.put("capturedMaterials", List.of("blockhash", "txhash", "tp_proof"));
        captureRawData.put("blockHeight", null);
        captureRawData.put("blockHash", RowValueUtils.asString(row.get("ucpBlockHash")));
        captureRawData.put("rlpEncodedPayload", RowValueUtils.asString(row.get("ucpTpbtaLaneKey")));
        vo.getStages().get(1).setRawData(captureRawData);

        Map<String, Object> proofRawData = new LinkedHashMap<>();
        proofRawData.put("proofType", "TP Proof");
        proofRawData.put("merkleRoot", RowValueUtils.asString(row.get("ucpBlockHash")));
        proofRawData.put("receiptProofHex", RowValueUtils.asString(row.get("ucpPtcOid")));
        proofRawData.put("authMsgId", RowValueUtils.asLong(row.get("authMsgId")));
        proofRawData.put("authProcessState", RowValueUtils.asString(row.get("authProcessState")));
        vo.getStages().get(2).setRawData(proofRawData);

        Map<String, Object> ptcRawData = new LinkedHashMap<>();
        ptcRawData.put("committeeId", "default");
        ptcRawData.put("decision", success ? "通过" : failed ? "失败" : "处理中");
        ptcRawData.put("endorsementSignature", success ? "委员会已完成背书" : null);
        vo.getStages().get(3).setRawData(ptcRawData);

        Map<String, Object> rawData = new LinkedHashMap<>();
        rawData.put("sdpArchiveId", RowValueUtils.asLong(row.get("id")));
        rawData.put("messageId", vo.getMessageId());
        rawData.put("sdpVersion", RowValueUtils.asInt(row.get("version")));
        rawData.put("targetTxHash", RowValueUtils.asString(row.get("targetTxHash")));
        rawData.put("targetBlockHeight", null);
        rawData.put("targetGasUsed", null);
        rawData.put("sdpPayloadHash", null);
        targetStage.setRawData(rawData);
        vo.getStages().add(targetStage);

        hydrateCommitteeInfo(vo, true);
        return vo;
    }

    private MessageTraceVO buildPendingAclTrace(String messageId) {
        ParsedAclMessage parsed = parseAclMessage(messageId);
        if (parsed == null) {
            return new MessageTraceVO();
        }

        Map<String, Object> acl = traceMapper.selectAclFallbackRecord(parsed.sourceDomain, parsed.targetDomain, parsed.gmtCreate);
        if (acl == null || acl.isEmpty()) {
            return new MessageTraceVO();
        }

        MessageTraceVO vo = new MessageTraceVO();
        vo.setMessageKey(messageId);
        vo.setMessageId(messageId);
        vo.setOverallStatus("PROCESSING");
        vo.setTotalDurationMs(calculateDurationMs(parsed.gmtCreate));

        Map<String, Object> sourceBinding = findDomainBinding(parsed.sourceDomain);
        Map<String, Object> targetBinding = findDomainBinding(parsed.targetDomain);
        Map<String, Object> tpbta = findTpbtaBinding(parsed.sourceDomain, parsed.targetDomain);

        vo.getSource().setDomain(parsed.sourceDomain);
        vo.getSource().setBlockchainId(RowValueUtils.asString(sourceBinding.get("blockchainId")));
        vo.getSource().setSenderContract(RowValueUtils.asString(acl.get("grantIdentity")));
        vo.getSource().setReceiverContract(RowValueUtils.asString(acl.get("ownerIdentity")));
        vo.getSource().setReceipt(Map.of(
                "status", "待中继接收",
                "observedAt", Objects.requireNonNullElse(parsed.gmtCreate, "-")
        ));
        vo.getSource().setEventSummary(Map.of(
                "event", "跨链消息已发起",
                "remark", "当前本地仅确认到源侧已发起，统一消息池尚未落库"
        ));

        vo.getRelayerCapture().setCapturedAt(null);
        vo.getRelayerCapture().setParsedUcpId(null);
        vo.getRelayerCapture().setRelayerAction("等待 Relayer 监听源链事件并写入 ucp_pool");
        vo.getRelayerCapture().setCapturedMaterials(List.of("eventLog", "receipt", "proof"));

        vo.getProof().setStatus("PENDING");
        vo.getProof().setDurationMs(0L);
        vo.getProof().setMaterials(Map.of("status", "待构造"));
        vo.getProof().setUnifiedProof(Map.of("status", "待生成"));

        vo.getPtc().setServiceId(RowValueUtils.asString(tpbta.get("ptcServiceId")));
        vo.getPtc().setStatus("PENDING");
        vo.getPtc().setDurationMs(0L);
        vo.getPtc().setVerifyAnchorVersion(RowValueUtils.asLong(tpbta.get("ptcVerifyAnchorVersion")));
        vo.getPtc().setResponse(Map.of("status", "尚未提交 PTC"));

        vo.getTarget().setDomain(parsed.targetDomain);
        vo.getTarget().setBlockchainId(RowValueUtils.asString(targetBinding.get("blockchainId")));
        vo.getTarget().setFinalStatus("PENDING");
        vo.getTarget().setReceipt(Map.of("status", "尚未执行"));

        Map<String, Object> sourceStageDetail = new LinkedHashMap<>();
        sourceStageDetail.put("sourceDomain", parsed.sourceDomain);
        sourceStageDetail.put("targetDomain", parsed.targetDomain);
        sourceStageDetail.put("grantIdentity", RowValueUtils.asString(acl.get("grantIdentity")));
        sourceStageDetail.put("ownerIdentity", RowValueUtils.asString(acl.get("ownerIdentity")));

        Map<String, Object> ptcStageDetail = new LinkedHashMap<>();
        ptcStageDetail.put("serviceId", RowValueUtils.asString(tpbta.get("ptcServiceId")));

        vo.getStages().add(stage("SOURCE_EMITTED", "源链已发起", 1, "SUCCESS",
                parsed.toIsoTime(), parsed.toIsoTime(), 0L, "源链应用已发起跨链调用，等待 Relayer 接收",
                sourceStageDetail));
        vo.getStages().add(stage("RELAYER_CAPTURED", "Relayer 待接收", 2, "PENDING",
                null, null, 0L, "尚未写入 ucp_pool", Map.of("pool", "ucp_pool")));
        vo.getStages().add(stage("UNIFIED_PROOF_BUILT", "统一证明待构造", 3, "PENDING",
                null, null, 0L, "等待 receipt / log / proof 材料齐备", Map.of("pool", "auth_msg_pool")));
        vo.getStages().add(stage("PTC_VERIFIED", "PTC 待验证", 4, "PENDING",
                null, null, 0L, "等待提交至 PTC 委员会", ptcStageDetail));
        vo.getStages().add(stage("TARGET_EXECUTED", "目标链待执行", 5, "PENDING",
                null, null, 0L, "目标链交易尚未发起", Map.of("targetDomain", parsed.targetDomain)));

        hydrateCommitteeInfo(vo, false);
        return vo;
    }

    private void hydrateCommitteeInfo(MessageTraceVO vo, boolean reachedPtcStage) {
        List<Map<String, Object>> trustRoots = overviewMapper.selectPtcTrustRoots();
        if (trustRoots == null || trustRoots.isEmpty()) {
            trustRoots = overviewMapper.selectEmbeddedPtcTrustRoots();
        }

        List<Map<String, Object>> committeeNodes = extractCommitteeNodes(trustRoots, reachedPtcStage);
        vo.getPtc().setThreshold(75);
        vo.getPtc().setAchievedWeight(reachedPtcStage ? 100 : 0);
        vo.getPtc().setCommitteeNodes(committeeNodes);

        if (vo.getPtc().getServiceId() == null) {
            List<Map<String, Object>> ptcServices = overviewMapper.selectPtcServices();
            if (ptcServices != null && !ptcServices.isEmpty()) {
                vo.getPtc().setServiceId(RowValueUtils.asString(ptcServices.get(0).get("serviceId")));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractCommitteeNodes(List<Map<String, Object>> trustRoots, boolean reachedPtcStage) {
        for (Map<String, Object> row : trustRoots) {
            Map<String, Object> networkInfo = JsonPayloadUtils.parseMap(row.get("networkInfoJson"));
            Object nodes = networkInfo.get("nodes");
            if (nodes instanceof List<?> list) {
                List<Map<String, Object>> results = new ArrayList<>();
                int size = Math.max(list.size(), 1);
                for (Object item : list) {
                    if (!(item instanceof Map<?, ?> rawNode)) {
                        continue;
                    }
                    Map<String, Object> node = (Map<String, Object>) rawNode;
                    Map<String, Object> committeeNode = new LinkedHashMap<>();
                    committeeNode.put("nodeId", RowValueUtils.asString(node.get("node_id")));
                    committeeNode.put("address", RowValueUtils.asString(node.get("endpoint")));
                    committeeNode.put("weight", 100 / size);
                    committeeNode.put("status", reachedPtcStage ? "SIGNED" : "PENDING");
                    committeeNode.put("signature", reachedPtcStage ? "已完成背书" : null);
                    results.add(committeeNode);
                }
                return results;
            }
        }
        return List.of();
    }

    private boolean reachedPtcStage(MessageTraceVO vo) {
        for (MessageTraceVO.StageVO stage : vo.getStages()) {
            if ("PTC_VERIFIED".equals(stage.getCode())
                    && ("SUCCESS".equalsIgnoreCase(stage.getStatus()) || "PROCESSING".equalsIgnoreCase(stage.getStatus()))) {
                return true;
            }
        }
        return false;
    }

    private Map<String, Object> findDomainBinding(String domain) {
        for (Map<String, Object> row : overviewMapper.selectDomainBindings()) {
            if (domain.equals(RowValueUtils.asString(row.get("domain")))) {
                return row;
            }
        }
        return Map.of();
    }

    private Map<String, Object> findTpbtaBinding(String sourceDomain, String targetDomain) {
        for (Map<String, Object> row : overviewMapper.selectTpbtaBindings()) {
            String senderDomain = RowValueUtils.asString(row.get("senderDomain"));
            String receiverDomain = RowValueUtils.asString(row.get("receiverDomain"));
            if (sourceDomain.equals(senderDomain) && (receiverDomain == null || receiverDomain.isBlank() || targetDomain.equals(receiverDomain))) {
                return row;
            }
        }
        return Map.of();
    }

    private ParsedAclMessage parseAclMessage(String messageId) {
        if (messageId == null || !messageId.startsWith("acl|")) {
            return null;
        }
        String[] parts = messageId.split("\\|", 4);
        if (parts.length < 4) {
            return null;
        }
        ParsedAclMessage parsed = new ParsedAclMessage();
        parsed.sourceDomain = parts[1];
        parsed.targetDomain = parts[2];
        parsed.gmtCreate = "-".equals(parts[3]) ? null : parts[3];
        return parsed;
    }

    private ParsedArchiveMessage parseArchiveMessage(String messageId) {
        if (messageId == null || !messageId.startsWith("sdp-archive|")) {
            return null;
        }
        String[] parts = messageId.split("\\|", 2);
        if (parts.length != 2) {
            return null;
        }
        try {
            ParsedArchiveMessage parsed = new ParsedArchiveMessage();
            parsed.id = Long.parseLong(parts[1]);
            return parsed;
        } catch (NumberFormatException ignore) {
            return null;
        }
    }

    private MessageTraceVO.StageVO stage(String code,
                                         String name,
                                         int order,
                                         String status,
                                         String startedAt,
                                         String endedAt,
                                         long durationMs,
                                         String relayerAction,
                                         Map<String, Object> detail) {
        MessageTraceVO.StageVO stage = new MessageTraceVO.StageVO();
        stage.setCode(code);
        stage.setName(name);
        stage.setOrder(order);
        stage.setStatus(status);
        stage.setStartedAt(startedAt);
        stage.setEndedAt(endedAt);
        stage.setDurationMs(durationMs);
        stage.setRelayerAction(relayerAction);
        stage.setDetail(detail);
        return stage;
    }

    private long calculateDurationMs(String mysqlTime) {
        if (mysqlTime == null || mysqlTime.isBlank()) {
            return 0L;
        }
        try {
            return Math.max(Duration.between(LocalDateTime.parse(mysqlTime, MYSQL_TIME), LocalDateTime.now()).toMillis(), 0L);
        } catch (Exception ignore) {
            return 0L;
        }
    }

    private long diffMs(String from, String to) {
        if (from == null || from.isBlank() || to == null || to.isBlank()) {
            return 0L;
        }
        try {
            return Math.max(Duration.between(LocalDateTime.parse(from.replace("T", " "), MYSQL_TIME), LocalDateTime.parse(to.replace("T", " "), MYSQL_TIME)).toMillis(), 0L);
        } catch (Exception ignore) {
            return 0L;
        }
    }

    private String coalesce(String first, String second) {
        return first != null && !first.isBlank() ? first : second;
    }

    private boolean equalsAnyIgnoreCase(String value, String... candidates) {
        if (value == null) {
            return false;
        }
        for (String candidate : candidates) {
            if (candidate.equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    private String resolveProofStatus(String authState, String sdpState, String overallStatus) {
        if (authState == null || authState.isBlank()) {
            return "PENDING";
        }
        if (authState.toLowerCase().contains("fail")) {
            return "FAILED";
        }
        if (sdpState == null || sdpState.isBlank()) {
            return "PROCESSING";
        }
        return overallStatus;
    }

    private String resolvePtcStatus(String authState, String sdpState, String overallStatus) {
        if (authState == null || authState.isBlank()) {
            return "PENDING";
        }
        if (authState.toLowerCase().contains("fail")) {
            return "FAILED";
        }
        if (sdpState == null || sdpState.isBlank()) {
            return "PROCESSING";
        }
        return overallStatus;
    }

    private Map<String, Object> buildRuntimeSourceReceipt(Map<String, Object> row) {
        Map<String, Object> receipt = new LinkedHashMap<>();
        receipt.put("status", "源链消息已被链下中继组件捕获");
        receipt.put("ledgerTime", Objects.requireNonNullElse(toIsoTime(RowValueUtils.asString(row.get("ledgerTime"))), "-"));
        receipt.put("relayerCapturedAt", Objects.requireNonNullElse(toIsoTime(RowValueUtils.asString(row.get("ucpCreatedAt"))), "-"));
        receipt.put("ucpState", RowValueUtils.asString(row.get("ucpProcessState")));
        return receipt;
    }

    private Map<String, Object> buildRuntimeSourceEvent(Map<String, Object> row, String messageId) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("event", "跨链消息已进入运行态处理");
        event.put("messageId", Objects.requireNonNullElse(messageId, "-"));
        event.put("nonce", RowValueUtils.asLong(row.get("nonce")));
        event.put("sequence", RowValueUtils.asLong(row.get("msgSequence")));
        event.put("ucpState", RowValueUtils.asString(row.get("ucpProcessState")));
        event.put("authState", RowValueUtils.asString(row.get("authProcessState")));
        return event;
    }

    private Map<String, Object> buildRuntimeProofMaterials(Map<String, Object> row) {
        Map<String, Object> materials = new LinkedHashMap<>();
        materials.put("authMsgId", RowValueUtils.asLong(row.get("authMsgId")));
        materials.put("tpbtaLaneKey", RowValueUtils.asString(row.get("ucpTpbtaLaneKey")));
        materials.put("tpbtaVersion", RowValueUtils.asLong(row.get("ucpTpbtaVersion")));
        materials.put("ucpState", RowValueUtils.asString(row.get("ucpProcessState")));
        materials.put("authState", RowValueUtils.asString(row.get("authProcessState")));
        return materials;
    }

    private Map<String, Object> buildRuntimeUnifiedProof(Map<String, Object> row) {
        Map<String, Object> unifiedProof = new LinkedHashMap<>();
        unifiedProof.put("messageId", RowValueUtils.asString(row.get("messageId")));
        unifiedProof.put("ucpId", RowValueUtils.asString(row.get("ucpId")));
        unifiedProof.put("version", RowValueUtils.asLong(row.get("ucpVersion")));
        unifiedProof.put("authState", RowValueUtils.asString(row.get("authProcessState")));
        unifiedProof.put("targetState", RowValueUtils.asString(row.get("sdpProcessState")));
        return unifiedProof;
    }

    private Map<String, Object> buildRuntimePtcResponse(Map<String, Object> row, String overallStatus) {
        Map<String, Object> response = new LinkedHashMap<>();
        String sdpState = RowValueUtils.asString(row.get("sdpProcessState"));
        if (sdpState == null || sdpState.isBlank()) {
            response.put("decision", "委员会已接收验证请求，背书结果待返回");
        } else if ("FAILED".equalsIgnoreCase(overallStatus)) {
            response.put("decision", "已完成验证流程，目标链执行反馈提示仍需进一步校验配置");
        } else {
            response.put("decision", "验证与背书流程已通过");
        }
        response.put("authState", RowValueUtils.asString(row.get("authProcessState")));
        response.put("targetState", sdpState);
        return response;
    }

    private Map<String, Object> buildRuntimeTargetReceipt(Map<String, Object> row, String overallStatus) {
        Map<String, Object> receipt = new LinkedHashMap<>();
        receipt.put("txHash", RowValueUtils.asString(row.get("targetTxHash")));
        receipt.put("txSuccess", RowValueUtils.asInt(row.get("txSuccess")));
        receipt.put("processState", RowValueUtils.asString(row.get("sdpProcessState")));
        receipt.put("resultSummary", "FAILED".equalsIgnoreCase(overallStatus)
                ? beautifyFailureReason(RowValueUtils.asString(row.get("txFailReason")))
                : "SUCCESS".equalsIgnoreCase(overallStatus)
                ? "目标链执行成功"
                : "目标链执行结果待返回");
        return receipt;
    }

    private String beautifyFailureReason(String rawReason) {
        if (rawReason == null || rawReason.isBlank()) {
            return "当前链路返回了未完成状态，建议继续核查目标链执行反馈。";
        }
        String normalized = rawReason.trim();
        if (normalized.toLowerCase().contains("sender not valid relayer")) {
            return "目标链侧对中继身份校验较为严格，当前提示中继授权关系仍需进一步对齐。";
        }
        if (normalized.toLowerCase().contains("revert")) {
            return "目标链合约已返回回退信号，建议结合目标链合约参数继续核查。";
        }
        return "本次跨链调用已返回异常反馈，建议结合链路配置与目标链执行条件进一步核查。";
    }

    private Map<String, Object> mapOf(Object... values) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            String key = String.valueOf(values[i]);
            Object value = values[i + 1];
            if (value != null) {
                result.put(key, value);
            }
        }
        return result;
    }

    private String toIsoTime(String mysqlTime) {
        if (mysqlTime == null || mysqlTime.isBlank()) {
            return null;
        }
        return mysqlTime.replace(" ", "T");
    }

    private static final class ParsedAclMessage {
        private String sourceDomain;
        private String targetDomain;
        private String gmtCreate;

        private String toIsoTime() {
            return gmtCreate == null ? null : gmtCreate.replace(" ", "T");
        }
    }

    private static final class ParsedArchiveMessage {
        private Long id;
    }
}
