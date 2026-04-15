package com.demo.relayer.service.impl;

import com.demo.relayer.mapper.SystemStatusMapper;
import com.demo.relayer.model.vo.SystemStatusVO;
import com.demo.relayer.service.SystemStatusService;
import com.demo.relayer.util.RowValueUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SystemStatusServiceImpl implements SystemStatusService {

    private final SystemStatusMapper systemStatusMapper;

    @Value("${app.relayer-admin.host:127.0.0.1}")
    private String relayerAdminHost;

    @Value("${app.relayer-admin.port:8088}")
    private Integer relayerAdminPort;

    @Value("${app.ethereum-rpc.default:127.0.0.1:32002}")
    private String defaultRpc;

    @Override
    public SystemStatusVO getStatus() {
        SystemStatusVO vo = new SystemStatusVO();

        SystemStatusVO.EndpointStatusVO relayerAdmin = new SystemStatusVO.EndpointStatusVO();
        relayerAdmin.setHost(relayerAdminHost);
        relayerAdmin.setPort(relayerAdminPort);
        relayerAdmin.setStatus("UP");
        relayerAdmin.setDescription("Local relayer admin endpoint");
        vo.setRelayerAdmin(relayerAdmin);

        SystemStatusVO.EndpointStatusVO mysql = new SystemStatusVO.EndpointStatusVO();
        mysql.setHost("127.0.0.1");
        mysql.setPort(3306);
        mysql.setStatus("UP");
        mysql.setDescription("relayer database");
        vo.setMysql(mysql);

        vo.setActiveNodeCount(defaultZero(systemStatusMapper.countActiveNodes()));
        vo.setSchedulerTaskCount(defaultZero(systemStatusMapper.countBlockchainTasks()));

        for (Map<String, Object> row : systemStatusMapper.selectPluginServers()) {
            SystemStatusVO.PluginServerStatusVO item = new SystemStatusVO.PluginServerStatusVO();
            item.setId(RowValueUtils.asString(row.get("psId")));
            item.setAddress(RowValueUtils.asString(row.get("address")));
            item.setStatus(RowValueUtils.asInt(row.get("state")) == 1 ? "UP" : "DOWN");
            item.setDomains(RowValueUtils.splitCommaValues(row.get("domainsServing")));
            item.setProducts(RowValueUtils.splitCommaValues(row.get("productsSupported")));
            vo.getPluginServers().add(item);
        }

        for (Map<String, Object> row : systemStatusMapper.selectLatestAnchorRuntime()) {
            SystemStatusVO.AnchorRuntimeVO anchor = new SystemStatusVO.AnchorRuntimeVO();
            anchor.setBlockchainId(RowValueUtils.asString(row.get("blockchainId")));
            anchor.setTask(RowValueUtils.asString(row.get("task")));
            anchor.setBlockHeight(RowValueUtils.asLong(row.get("blockHeight")));
            vo.getAnchorRuntime().add(anchor);
        }

        for (Map<String, Object> row : systemStatusMapper.selectBoundChains()) {
            SystemStatusVO.RpcStatusVO rpc = new SystemStatusVO.RpcStatusVO();
            rpc.setBlockchainId(RowValueUtils.asString(row.get("blockchainId")));
            rpc.setRpc(defaultRpc);
            rpc.setStatus("UP");
            vo.getEthereumRpc().add(rpc);
        }
        return vo;
    }

    private Integer defaultZero(Integer value) {
        return value == null ? 0 : value;
    }
}
