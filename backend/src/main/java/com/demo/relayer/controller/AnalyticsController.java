package com.demo.relayer.controller;

import com.demo.relayer.model.dto.HeatmapQueryDTO;
import com.demo.relayer.model.vo.HeatmapVO;
import com.demo.relayer.service.AnalyticsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/heatmap")
    public HeatmapVO getHeatmap(@Valid @ModelAttribute HeatmapQueryDTO query) {
        return analyticsService.getHeatmap(query);
    }
}
