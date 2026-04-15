package com.demo.relayer.service;

import com.demo.relayer.model.vo.MessageTraceVO;

public interface TraceService {

    MessageTraceVO getTrace(String messageId);
}
