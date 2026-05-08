package com.demo.relayer.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface TraceMapper {

    Map<String, Object> selectLifecycleByMessageId(@Param("messageId") String messageId);

    List<Map<String, Object>> selectStageEvents(@Param("messageKey") String messageKey);

    Map<String, Object> selectAclFallbackRecord(@Param("sourceDomain") String sourceDomain,
                                                @Param("targetDomain") String targetDomain,
                                                @Param("gmtCreate") String gmtCreate);

    Map<String, Object> selectArchiveTraceByMessageId(@Param("messageId") String messageId);

    Map<String, Object> selectArchiveTraceById(@Param("id") Long id);

    Map<String, Object> selectRuntimeTraceByMessageId(@Param("messageId") String messageId);

    /**
     * 关联 ucp_pool、auth_msg_pool、sdp_msg_pool 查询原始协议数据
     */
    List<Map<String, Object>> selectProtocolRawData(@Param("ucpId") String ucpId);
}
