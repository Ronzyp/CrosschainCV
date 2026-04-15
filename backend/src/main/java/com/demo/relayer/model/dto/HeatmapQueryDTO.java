package com.demo.relayer.model.dto;

import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class HeatmapQueryDTO {

    @Pattern(regexp = "chain|domain|app")
    private String level = "domain";

    private String from;

    private String to;

    private Boolean excludeSelfLoop = true;
}
