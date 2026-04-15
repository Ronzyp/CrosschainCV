package com.demo.relayer.service;

import com.demo.relayer.model.dto.LiveFeedQueryDTO;
import com.demo.relayer.model.vo.LiveFeedPageVO;
import com.demo.relayer.model.vo.OverviewSummaryVO;
import com.demo.relayer.model.vo.OverviewTopologyVO;

public interface OverviewService {

    OverviewSummaryVO getSummary();

    OverviewTopologyVO getTopology();

    LiveFeedPageVO getLiveFeed(LiveFeedQueryDTO query);
}
