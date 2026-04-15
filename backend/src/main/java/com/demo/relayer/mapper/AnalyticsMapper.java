package com.demo.relayer.mapper;

import com.demo.relayer.model.dto.HeatmapQueryDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AnalyticsMapper {

    List<Map<String, Object>> selectHeatmapCells(@Param("query") HeatmapQueryDTO query);

    List<Map<String, Object>> selectLifecycleRoutes(@Param("query") HeatmapQueryDTO query);

    List<Map<String, Object>> selectSdpArchiveRoutes(@Param("query") HeatmapQueryDTO query);

    List<Map<String, Object>> selectSdpRoutes(@Param("query") HeatmapQueryDTO query);
}
