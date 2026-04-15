package com.demo.relayer.mapper;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

@Mapper
public interface SystemStatusMapper {

    List<Map<String, Object>> selectPluginServers();

    List<Map<String, Object>> selectLatestAnchorRuntime();

    List<Map<String, Object>> selectBoundChains();

    Integer countActiveNodes();

    Integer countBlockchainTasks();
}
