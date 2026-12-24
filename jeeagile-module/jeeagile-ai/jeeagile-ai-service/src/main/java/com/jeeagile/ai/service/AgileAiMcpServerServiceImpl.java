package com.jeeagile.ai.service;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jeeagile.ai.entity.AgileAiAgentTool;
import com.jeeagile.ai.entity.AgileAiMcpServer;
import com.jeeagile.ai.entity.AgileAiTool;
import com.jeeagile.ai.mapper.AgileAiAgentToolMapper;
import com.jeeagile.ai.mapper.AgileAiMcpServerMapper;
import com.jeeagile.ai.mapper.AgileAiToolMapper;
import com.jeeagile.ai.util.AgileAiConfigValidator;
import com.jeeagile.ai.util.AgileAiCryptoUtil;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.ai.vo.AgileAiSyncResultVo;
import com.jeeagile.ai.vo.AgileAiSyncToolVo;
import com.jeeagile.core.constants.AgileSwitchStatus;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.util.AgileStringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author JeeAgile
 * @description AI MCP 服务 Service 实现
 */
@AgileService
public class AgileAiMcpServerServiceImpl extends AgileAiBaseServiceImpl<AgileAiMcpServerMapper, AgileAiMcpServer> implements IAgileAiMcpServerService {
    @Autowired
    private AgileAiToolMapper agileAiToolMapper;
    @Autowired
    private AgileAiAgentToolMapper agileAiAgentToolMapper;
    @Autowired
    private AgileAiCryptoUtil agileAiCryptoUtil;

    @Override
    public LambdaQueryWrapper<AgileAiMcpServer> queryWrapper(AgileAiMcpServer agileAiMcpServer) {
        LambdaQueryWrapper<AgileAiMcpServer> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiMcpServer != null) {
            if (AgileStringUtil.isNotEmpty(agileAiMcpServer.getServerCode())) {
                lambdaQueryWrapper.like(AgileAiMcpServer::getServerCode, agileAiMcpServer.getServerCode());
            }
            if (AgileStringUtil.isNotEmpty(agileAiMcpServer.getServerName())) {
                lambdaQueryWrapper.like(AgileAiMcpServer::getServerName, agileAiMcpServer.getServerName());
            }
            if (AgileStringUtil.isNotEmpty(agileAiMcpServer.getTransport())) {
                lambdaQueryWrapper.eq(AgileAiMcpServer::getTransport, agileAiMcpServer.getTransport());
            }
            if (AgileStringUtil.isNotEmpty(agileAiMcpServer.getServerStatus())) {
                lambdaQueryWrapper.eq(AgileAiMcpServer::getServerStatus, agileAiMcpServer.getServerStatus());
            }
            if (AgileStringUtil.isNotEmpty(agileAiMcpServer.getHealthStatus())) {
                lambdaQueryWrapper.eq(AgileAiMcpServer::getHealthStatus, agileAiMcpServer.getHealthStatus());
            }
        }
        lambdaQueryWrapper.orderByAsc(AgileAiMcpServer::getSort).orderByAsc(AgileAiMcpServer::getServerCode);
        return lambdaQueryWrapper;
    }

    @Override
    public void validateModel(AgileAiMcpServer agileAiMcpServer) {
        LambdaQueryWrapper<AgileAiMcpServer> queryWrapper = new LambdaQueryWrapper<>();
        if (AgileStringUtil.isNotEmpty(agileAiMcpServer.getId())) {
            queryWrapper.ne(AgileAiMcpServer::getId, agileAiMcpServer.getId());
        }
        queryWrapper.eq(AgileAiMcpServer::getServerCode, agileAiMcpServer.getServerCode() == null ? null : agileAiMcpServer.getServerCode().trim());
        if (this.count(queryWrapper) > 0) {
            throw new AgileValidateException("服务编码已存在！");
        }
        String transport = agileAiMcpServer.getTransport() == null ? null : agileAiMcpServer.getTransport().trim();
        if (transport == null || !AgileAiConfigValidator.MCP_TRANSPORTS.contains(transport)) {
            throw new AgileValidateException("传输方式非法！");
        }
        if ("builtin".equals(transport)) {
            String serverCode = agileAiMcpServer.getServerCode() == null ? null : agileAiMcpServer.getServerCode().trim();
            if (serverCode == null || !AgileAiConfigValidator.BUILTIN_MCP_SERVERS.contains(serverCode)) {
                throw new AgileValidateException("内置服务编码仅支持 jeeagile_system、jeeagile_db！");
            }
        } else {
            if (agileAiMcpServer.getTimeoutMs() != null
                    && (agileAiMcpServer.getTimeoutMs() < AgileAiConfigValidator.MIN_MCP_TIMEOUT_MS
                    || agileAiMcpServer.getTimeoutMs() > AgileAiConfigValidator.MAX_MCP_TIMEOUT_MS)) {
                throw new AgileValidateException("超时时间必须在1000~120000毫秒之间！");
            }
        }
    }

    @Override
    public void saveModelValidate(AgileAiMcpServer agileAiMcpServer) {
        this.validateModel(agileAiMcpServer);
        String transport = agileAiMcpServer.getTransport().trim();
        if (!"builtin".equals(transport)) {
            AgileAiConfigValidator.validateServerConfig(transport, agileAiMcpServer.getServerConfig());
        }
    }

    @Override
    public void updateModelValidate(AgileAiMcpServer agileAiMcpServer) {
        AgileAiMcpServer original = this.getById(agileAiMcpServer.getId());
        if (original == null) {
            throw new AgileValidateException("MCP服务不存在！");
        }
        String originalTransport = original.getTransport();
        String incomingTransport = agileAiMcpServer.getTransport() == null ? null : agileAiMcpServer.getTransport().trim();
        String incomingCode = agileAiMcpServer.getServerCode() == null ? null : agileAiMcpServer.getServerCode().trim();
        if ("builtin".equals(originalTransport)) {
            if (incomingCode != null && !incomingCode.equals(original.getServerCode())) {
                throw new AgileValidateException("内置服务编码不允许修改！");
            }
            if (incomingTransport != null && !"builtin".equals(incomingTransport)) {
                throw new AgileValidateException("内置服务传输方式不允许修改！");
            }
            return;
        }
        if ("builtin".equals(incomingTransport)) {
            throw new AgileValidateException("不允许将普通服务修改为内置服务！");
        }
        String effectiveTransport = AgileStringUtil.isEmpty(incomingTransport) ? originalTransport : incomingTransport;
        if (effectiveTransport == null || !AgileAiConfigValidator.MCP_TRANSPORTS.contains(effectiveTransport) || "builtin".equals(effectiveTransport)) {
            throw new AgileValidateException("传输方式非法！");
        }
        if (incomingCode != null) {
            LambdaQueryWrapper<AgileAiMcpServer> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.ne(AgileAiMcpServer::getId, agileAiMcpServer.getId());
            queryWrapper.eq(AgileAiMcpServer::getServerCode, incomingCode);
            if (this.count(queryWrapper) > 0) {
                throw new AgileValidateException("服务编码已存在！");
            }
        }
        if (agileAiMcpServer.getTimeoutMs() != null
                && (agileAiMcpServer.getTimeoutMs() < AgileAiConfigValidator.MIN_MCP_TIMEOUT_MS
                || agileAiMcpServer.getTimeoutMs() > AgileAiConfigValidator.MAX_MCP_TIMEOUT_MS)) {
            throw new AgileValidateException("超时时间必须在1000~120000毫秒之间！");
        }
        boolean transportChanged = !effectiveTransport.equals(original.getTransport());
        String originalSummary = this.resolveConfigSummary(original.getTransport(), original.getServerConfig());
        boolean placeholder = AgileAiConfigValidator.isPlaceholder(agileAiMcpServer.getServerConfig(), originalSummary);
        if (transportChanged && placeholder) {
            throw new AgileValidateException("变更传输方式时必须重新填写服务配置！");
        }
        if (!placeholder || transportChanged) {
            AgileAiConfigValidator.validateServerConfig(effectiveTransport, agileAiMcpServer.getServerConfig());
        }
    }

    @Override
    public void saveModelBefore(AgileAiMcpServer agileAiMcpServer) {
        if (AgileStringUtil.isEmpty(agileAiMcpServer.getServerStatus())) {
            agileAiMcpServer.setServerStatus(AgileSwitchStatus.DISABLE);
        }
        if (agileAiMcpServer.getServerCode() != null) {
            agileAiMcpServer.setServerCode(agileAiMcpServer.getServerCode().trim());
        }
        if (agileAiMcpServer.getServerName() != null) {
            agileAiMcpServer.setServerName(agileAiMcpServer.getServerName().trim());
        }
        String transport = agileAiMcpServer.getTransport() == null ? null : agileAiMcpServer.getTransport().trim();
        agileAiMcpServer.setTransport(transport);
        agileAiMcpServer.setHealthStatus("unknown");
        agileAiMcpServer.setProtocolVersion(null);
        agileAiMcpServer.setLastSyncTime(null);
        agileAiMcpServer.setLastSyncError(null);
        if ("builtin".equals(transport)) {
            agileAiMcpServer.setServerConfig(agileAiCryptoUtil.encrypt("{}"));
            agileAiMcpServer.setTimeoutMs(AgileAiConfigValidator.DEFAULT_MCP_TIMEOUT_MS);
        } else {
            if (agileAiMcpServer.getTimeoutMs() == null) {
                agileAiMcpServer.setTimeoutMs(AgileAiConfigValidator.DEFAULT_MCP_TIMEOUT_MS);
            }
            agileAiMcpServer.setServerConfig(agileAiCryptoUtil.encrypt(agileAiMcpServer.getServerConfig().trim()));
        }
        agileAiMcpServer.setTransportChanged(false);
    }

    @Override
    public void updateModelBefore(AgileAiMcpServer agileAiMcpServer) {
        AgileAiMcpServer original = this.getById(agileAiMcpServer.getId());
        if (original == null) {
            throw new AgileValidateException("MCP服务不存在！");
        }
        if ("builtin".equals(original.getTransport())) {
            agileAiMcpServer.setServerCode(original.getServerCode());
            agileAiMcpServer.setTransport(original.getTransport());
            agileAiMcpServer.setServerConfig(original.getServerConfig());
            agileAiMcpServer.setTimeoutMs(original.getTimeoutMs());
            agileAiMcpServer.setTransportChanged(false);
        } else {
            String incomingTransport = agileAiMcpServer.getTransport() == null ? null : agileAiMcpServer.getTransport().trim();
            String effectiveTransport = AgileStringUtil.isEmpty(incomingTransport) ? original.getTransport() : incomingTransport;
            if (agileAiMcpServer.getServerCode() == null) {
                agileAiMcpServer.setServerCode(original.getServerCode());
            } else {
                agileAiMcpServer.setServerCode(agileAiMcpServer.getServerCode().trim());
            }
            agileAiMcpServer.setTransport(effectiveTransport);
            if (agileAiMcpServer.getTimeoutMs() == null) {
                agileAiMcpServer.setTimeoutMs(original.getTimeoutMs() == null
                        ? AgileAiConfigValidator.DEFAULT_MCP_TIMEOUT_MS : original.getTimeoutMs());
            }
            String originalSummary = this.resolveConfigSummary(original.getTransport(), original.getServerConfig());
            if (AgileAiConfigValidator.isPlaceholder(agileAiMcpServer.getServerConfig(), originalSummary)) {
                agileAiMcpServer.setServerConfig(original.getServerConfig());
            } else {
                agileAiMcpServer.setServerConfig(agileAiCryptoUtil.encrypt(agileAiMcpServer.getServerConfig().trim()));
            }
            agileAiMcpServer.setTransportChanged(!effectiveTransport.equals(original.getTransport()));
        }
        agileAiMcpServer.setHealthStatus(original.getHealthStatus());
        agileAiMcpServer.setProtocolVersion(original.getProtocolVersion());
        agileAiMcpServer.setLastSyncTime(original.getLastSyncTime());
        agileAiMcpServer.setLastSyncError(original.getLastSyncError());
        if (AgileStringUtil.isEmpty(agileAiMcpServer.getServerStatus())) {
            agileAiMcpServer.setServerStatus(original.getServerStatus());
        }
        if (agileAiMcpServer.getServerName() == null) {
            agileAiMcpServer.setServerName(original.getServerName());
        } else {
            agileAiMcpServer.setServerName(agileAiMcpServer.getServerName().trim());
        }
        agileAiMcpServer.setUpdateValue();
    }

    @Override
    public boolean updateModelAfter(AgileAiMcpServer agileAiMcpServer, boolean updateFlag) {
        if (updateFlag && Boolean.TRUE.equals(agileAiMcpServer.getTransportChanged())) {
            LambdaUpdateWrapper<AgileAiMcpServer> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(AgileAiMcpServer::getId, agileAiMcpServer.getId());
            updateWrapper.set(AgileAiMcpServer::getProtocolVersion, null);
            updateWrapper.set(AgileAiMcpServer::getUpdateUser, AgileSecurityContext.getUserId());
            updateWrapper.set(AgileAiMcpServer::getUpdateTime, new Date());
            this.update(updateWrapper);
        }
        return updateFlag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteModel(Serializable id) {
        List<AgileAiTool> toolList = agileAiToolMapper.selectList(new LambdaQueryWrapper<AgileAiTool>()
                .eq(AgileAiTool::getServerId, id));
        if (toolList != null && !toolList.isEmpty()) {
            List<String> toolIds = new ArrayList<>();
            for (AgileAiTool tool : toolList) {
                if (tool != null && AgileStringUtil.isNotEmpty(tool.getId())) {
                    toolIds.add(tool.getId());
                }
            }
            if (!toolIds.isEmpty()) {
                agileAiAgentToolMapper.delete(new LambdaQueryWrapper<AgileAiAgentTool>()
                        .in(AgileAiAgentTool::getToolId, toolIds));
            }
            agileAiToolMapper.delete(new LambdaQueryWrapper<AgileAiTool>()
                    .eq(AgileAiTool::getServerId, id));
        }
        this.removeById(id);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgileAiSyncResultVo saveSyncTools(Serializable id, List<AgileAiSyncToolVo> tools) {
        AgileAiMcpServer agileAiMcpServer = this.getById(id);
        if (agileAiMcpServer == null) {
            throw new AgileValidateException("MCP服务不存在！");
        }
        List<AgileAiTool> existingToolList = agileAiToolMapper.selectList(new LambdaQueryWrapper<AgileAiTool>()
                .eq(AgileAiTool::getServerId, id));
        Map<String, AgileAiTool> existingByName = new LinkedHashMap<>();
        if (existingToolList != null) {
            for (AgileAiTool tool : existingToolList) {
                if (tool != null && AgileStringUtil.isNotEmpty(tool.getRemoteName())) {
                    existingByName.put(tool.getRemoteName(), tool);
                }
            }
        }
        Map<String, AgileAiSyncToolVo> incoming = new LinkedHashMap<>();
        if (tools != null) {
            for (AgileAiSyncToolVo tool : tools) {
                if (tool == null || AgileStringUtil.isEmpty(tool.getName()) || tool.getName().trim().isEmpty()) {
                    continue;
                }
                String remoteName = AgileAiConfigValidator.truncate(tool.getName().trim(), 200);
                incoming.put(remoteName, tool);
            }
        }
        Set<String> usedCodes = new HashSet<>();
        List<AgileAiTool> codeList = agileAiToolMapper.selectList(new LambdaQueryWrapper<AgileAiTool>()
                .select(AgileAiTool::getToolCode));
        if (codeList != null) {
            for (AgileAiTool tool : codeList) {
                if (tool != null && AgileStringUtil.isNotEmpty(tool.getToolCode())) {
                    usedCodes.add(tool.getToolCode());
                }
            }
        }
        int added = 0;
        int updated = 0;
        int disabled = 0;
        for (Map.Entry<String, AgileAiSyncToolVo> entry : incoming.entrySet()) {
            String remoteName = entry.getKey();
            AgileAiSyncToolVo syncTool = entry.getValue();
            String schemaJson = syncTool.getInputSchema() == null ? "{}" : JSON.toJSONString(syncTool.getInputSchema());
            AgileAiTool existing = existingByName.get(remoteName);
            if (existing != null) {
                AgileAiTool updateTool = new AgileAiTool();
                updateTool.setId(existing.getId());
                updateTool.setToolSchema(schemaJson);
                updateTool.setUpdateValue();
                agileAiToolMapper.updateById(updateTool);
                updated++;
            } else {
                String toolCode = AgileAiConfigValidator.generateToolCode(agileAiMcpServer.getServerCode(), remoteName, usedCodes);
                usedCodes.add(toolCode);
                AgileAiTool newTool = new AgileAiTool();
                newTool.setToolCode(toolCode);
                newTool.setToolName(AgileAiConfigValidator.truncate(remoteName, 100));
                newTool.setToolType("mcp");
                newTool.setServerId(agileAiMcpServer.getId());
                newTool.setRemoteName(AgileAiConfigValidator.truncate(remoteName, 200));
                newTool.setToolDesc(AgileAiConfigValidator.truncate(syncTool.getDescription(), 300));
                newTool.setToolSchema(schemaJson);
                newTool.setToolStatus(AgileSwitchStatus.ENABLE);
                agileAiToolMapper.insert(newTool);
                added++;
            }
        }
        for (Map.Entry<String, AgileAiTool> entry : existingByName.entrySet()) {
            String remoteName = entry.getKey();
            AgileAiTool existing = entry.getValue();
            if (!incoming.containsKey(remoteName) && !AgileSwitchStatus.DISABLE.equals(existing.getToolStatus())) {
                AgileAiTool disableTool = new AgileAiTool();
                disableTool.setId(existing.getId());
                disableTool.setToolStatus(AgileSwitchStatus.DISABLE);
                disableTool.setUpdateValue();
                agileAiToolMapper.updateById(disableTool);
                disabled++;
            }
        }
        return new AgileAiSyncResultVo().setAdded(added).setUpdated(updated).setDisabled(disabled);
    }

    @Override
    protected void fillTransient(AgileAiMcpServer agileAiMcpServer) {
        if (agileAiMcpServer == null) {
            return;
        }
        String summary = "";
        if (AgileStringUtil.isNotEmpty(agileAiMcpServer.getServerConfig())) {
            summary = this.resolveConfigSummary(agileAiMcpServer.getTransport(), agileAiMcpServer.getServerConfig());
        }
        agileAiMcpServer.setConfigSummary(summary);
        agileAiMcpServer.setServerConfig(null);
    }

    @Override
    public List<AgileAiOptionVo> selectOptions() {
        LambdaQueryWrapper<AgileAiMcpServer> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AgileAiMcpServer::getServerStatus, AgileSwitchStatus.ENABLE);
        queryWrapper.orderByAsc(AgileAiMcpServer::getSort).orderByAsc(AgileAiMcpServer::getServerCode);
        List<AgileAiMcpServer> serverList = this.list(queryWrapper);
        List<AgileAiOptionVo> optionList = new ArrayList<>();
        if (serverList != null) {
            for (AgileAiMcpServer server : serverList) {
                optionList.add(new AgileAiOptionVo()
                        .setId(server.getId())
                        .setCode(server.getServerCode())
                        .setName(server.getServerName())
                        .setType(server.getTransport())
                        .setStatus(server.getServerStatus())
                        .setDesc(server.getServerDesc()));
            }
        }
        return optionList;
    }

    private String resolveConfigSummary(String transport, String cipherText) {
        if (AgileStringUtil.isEmpty(cipherText)) {
            return "";
        }
        try {
            return agileAiCryptoUtil.configSummary(transport, agileAiCryptoUtil.decrypt(cipherText));
        } catch (Exception ex) {
            logger.warn("服务配置解密失败：{}", ex.getMessage());
            return "";
        }
    }
}
