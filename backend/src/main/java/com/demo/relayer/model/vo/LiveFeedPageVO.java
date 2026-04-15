package com.demo.relayer.model.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class LiveFeedPageVO {

    private Long total = 0L;
    private List<LiveFeedItemVO> records = new ArrayList<>();
}
