package com.demo.relayer.controller;

import com.demo.relayer.model.vo.SystemStatusVO;
import com.demo.relayer.service.SystemStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemController {

    private final SystemStatusService systemStatusService;

    @GetMapping("/status")
    public SystemStatusVO getStatus() {
        return systemStatusService.getStatus();
    }
}
