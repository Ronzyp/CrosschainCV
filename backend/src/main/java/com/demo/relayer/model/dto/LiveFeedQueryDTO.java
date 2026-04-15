package com.demo.relayer.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class LiveFeedQueryDTO {

    @Min(1)
    private Integer page = 1;

    @Min(1)
    @Max(100)
    private Integer size = 20;

    private String status;

    private String sourceDomain;

    private String targetDomain;

    public int getOffset() {
        return (page - 1) * size;
    }
}
