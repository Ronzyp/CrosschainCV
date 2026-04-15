package com.demo.relayer.model.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SystemStatusVO {

    private EndpointStatusVO relayerAdmin;
    private List<PluginServerStatusVO> pluginServers = new ArrayList<>();
    private EndpointStatusVO mysql;
    private List<RpcStatusVO> ethereumRpc = new ArrayList<>();
    private Integer activeNodeCount;
    private Integer schedulerTaskCount;
    private List<AnchorRuntimeVO> anchorRuntime = new ArrayList<>();

    @Data
    public static class EndpointStatusVO {
        private String host;
        private Integer port;
        private String status;
        private String description;
    }

    @Data
    public static class PluginServerStatusVO {
        private String id;
        private String address;
        private String status;
        private List<String> domains = new ArrayList<>();
        private List<String> products = new ArrayList<>();
    }

    @Data
    public static class RpcStatusVO {
        private String blockchainId;
        private String rpc;
        private String status;
    }

    @Data
    public static class AnchorRuntimeVO {
        private String blockchainId;
        private String task;
        private Long blockHeight;
    }
}
