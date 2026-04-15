package com.demo.relayer.controller;

import com.demo.relayer.model.vo.MessageTraceVO;
import com.demo.relayer.service.TraceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/trace")
@RequiredArgsConstructor
public class TraceController {

    private final TraceService traceService;

    @GetMapping("/{messageId}")
    public MessageTraceVO getTrace(@PathVariable String messageId) {
        return traceService.getTrace(messageId);
    }
}
