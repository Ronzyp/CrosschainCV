package com.demo.relayer.mapper;

import com.demo.relayer.model.dto.LiveFeedQueryDTO;
import com.demo.relayer.model.vo.LiveFeedItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface OverviewMapper {

    Map<String, Object> selectOverviewSummary();

    List<Map<String, Object>> selectDomainBindings();

    List<Map<String, Object>> selectTpbtaBindings();

    List<Map<String, Object>> selectAclEdges();

    List<Map<String, Object>> selectPluginServers();

    List<Map<String, Object>> selectPtcServices();

    List<Map<String, Object>> selectPtcTrustRoots();

    List<Map<String, Object>> selectEmbeddedPtcTrustRoots();

    Map<String, Object> selectTopologyMeta();

    Map<String, Object> selectSdpArchiveSummary();

    List<Map<String, Object>> selectArchiveDomains();

    List<LiveFeedItemVO> selectPoolLiveFeed();

    List<LiveFeedItemVO> selectSdpArchiveLiveFeed(@Param("query") LiveFeedQueryDTO query);

    Long countSdpArchiveLiveFeed(@Param("query") LiveFeedQueryDTO query);

    List<LiveFeedItemVO> selectLiveFeed(@Param("query") LiveFeedQueryDTO query);

    Long countLiveFeed(@Param("query") LiveFeedQueryDTO query);
}
