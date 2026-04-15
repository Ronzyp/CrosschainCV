package com.demo.relayer.controller;

import com.demo.relayer.model.dto.LiveFeedQueryDTO;
import com.demo.relayer.model.vo.LiveFeedPageVO;
import com.demo.relayer.model.vo.OverviewSummaryVO;
import com.demo.relayer.model.vo.OverviewTopologyVO;
import com.demo.relayer.service.OverviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/overview")
@RequiredArgsConstructor
public class OverviewController {

    private final OverviewService overviewService;

    @GetMapping("/summary")
    public OverviewSummaryVO getSummary() {
        return overviewService.getSummary();
    }

    @GetMapping("/topology")
    public OverviewTopologyVO getTopology() {
        return overviewService.getTopology();
    }

    @GetMapping("/live-feed")
    public LiveFeedPageVO getLiveFeed(@Valid @ModelAttribute LiveFeedQueryDTO query) {
        return overviewService.getLiveFeed(query);
    }
}
