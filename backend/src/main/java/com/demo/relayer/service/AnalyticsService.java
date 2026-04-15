package com.demo.relayer.service;

import com.demo.relayer.model.dto.HeatmapQueryDTO;
import com.demo.relayer.model.vo.HeatmapVO;

public interface AnalyticsService {

    HeatmapVO getHeatmap(HeatmapQueryDTO query);
}
