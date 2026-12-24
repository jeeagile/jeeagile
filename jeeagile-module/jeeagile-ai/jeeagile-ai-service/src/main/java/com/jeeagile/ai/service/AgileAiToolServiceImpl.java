package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jeeagile.ai.entity.AgileAiAgentTool;
import com.jeeagile.ai.entity.AgileAiMcpServer;
import com.jeeagile.ai.entity.AgileAiTool;
import com.jeeagile.ai.mapper.AgileAiAgentToolMapper;
import com.jeeagile.ai.mapper.AgileAiMcpServerMapper;
import com.jeeagile.ai.mapper.AgileAiToolMapper;
import com.jeeagile.ai.util.AgileAiConfigValidator;
import com.jeeagile.ai.util.AgileAiCryptoUtil;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.core.constants.AgileSwitchStatus;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.util.AgileStringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author JeeAgile
 * @description AI 工具 Service 实现
 */
@AgileService
public class AgileAiToolServiceImpl extends AgileAiBaseServiceImpl<AgileAiToolMapper, AgileAiTool> implements IAgileAiToolService {
    @Autowired
    private AgileAiAgentToolMapper agileAiAgentToolMapper;
    @Autowired
    private AgileAiMcpServerMapper agileAiMcpServerMapper;
    @Autowired
    private AgileAiCryptoUtil agileAiCryptoUtil;

    @Override
    public LambdaQueryWrapper<AgileAiTool> queryWrapper(AgileAiTool agileAiTool) {
        LambdaQueryWrapper<AgileAiTool> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiTool != null) {
            if (AgileStringUtil.isNotEmpty(agileAiTool.getToolName())) {
                lambdaQueryWrapper.like(AgileAiTool::getToolName, agileAiTool.getToolName());
            }
            if (AgileStringUtil.isNotEmpty(agileAiTool.getToolCode())) {
                lambdaQueryWrapper.like(AgileAiTool::getToolCode, agileAiTool.getToolCode());
            }
            if (AgileStringUtil.isNotEmpty(agileAiTool.getToolType())) {
                lambdaQueryWrapper.eq(AgileAiTool::getToolType, agileAiTool.getToolType());
            }
            if (AgileStringUtil.isNotEmpty(agileAiTool.getToolStatus())) {
                lambdaQueryWrapper.eq(AgileAiTool::getToolStatus, agileAiTool.getToolStatus());
            }
            if (AgileStringUtil.isNotEmpty(agileAiTool.getServerId())) {
                lambdaQueryWrapper.eq(AgileAiTool::getServerId, agileAiTool.getServerId());
            }
        }
        lambdaQueryWrapper.orderByAsc(AgileAiTool::getSort).orderByAsc(AgileAiTool::getToolCode);
        return lambdaQueryWrapper;
    }

    @Override
    public void validateModel(AgileAiTool agileAiTool) {
        LambdaQueryWrapper<AgileAiTool> queryWrapper = new LambdaQueryWrapper<>();
        if (AgileStringUtil.isNotEmpty(agileAiTool.getId())) {
            queryWrapper.ne(AgileAiTool::getId, agileAiTool.getId());
        }
        queryWrapper.eq(AgileAiTool::getToolCode, agileAiTool.getToolCode() == null ? null : agileAiTool.getToolCode().trim());
        if (this.count(queryWrapper) > 0) {
            throw new AgileValidateException("工具编码已存在！");
        }
        String toolType = agileAiTool.getToolType() == null ? null : agileAiTool.getToolType().trim();
        if (toolType == null || !AgileAiConfigValidator.TOOL_TYPES.contains(toolType)) {
            throw new AgileValidateException("工具类型非法！");
        }
        AgileAiConfigValidator.validateJsonIfNotEmpty(agileAiTool.getToolSchema(), "工具参数Schema");
    }

    @Override
    public void saveModelValidate(AgileAiTool agileAiTool) {
        this.validateModel(agileAiTool);
        String toolType = agileAiTool.getToolType().trim();
        if ("mcp".equals(toolType)) {
            throw new AgileValidateException("MCP工具仅支持同步生成，不允许手动新增！");
        }
        if ("local".equals(toolType)) {
            String toolCode = agileAiTool.getToolCode() == null ? null : agileAiTool.getToolCode().trim();
            if (toolCode == null || !AgileAiConfigValidator.BUILTIN_LOCAL_TOOLS.contains(toolCode)) {
                throw new AgileValidateException("内置工具编码仅支持 get_current_time、calc！");
            }
            AgileAiConfigValidator.validateLocalToolConfig(agileAiTool.getToolConfig());
        } else if ("http".equals(toolType)) {
            AgileAiConfigValidator.validateHttpToolConfig(agileAiTool.getToolConfig());
        }
    }

    @Override
    public void updateModelValidate(AgileAiTool agileAiTool) {
        AgileAiTool original = this.getById(agileAiTool.getId());
        if (original == null) {
            throw new AgileValidateException("工具不存在！");
        }
        String toolType = original.getToolType();
        if ("mcp".equals(toolType)) {
            return;
        }
        AgileAiConfigValidator.validateJsonIfNotEmpty(agileAiTool.getToolSchema(), "工具参数Schema");
        if ("http".equals(toolType)) {
            String originalSummary = this.resolveConfigSummary("http", original.getToolConfig());
            if (!AgileAiConfigValidator.isPlaceholder(agileAiTool.getToolConfig(), originalSummary)) {
                AgileAiConfigValidator.validateHttpToolConfig(agileAiTool.getToolConfig());
            }
        }
    }

    @Override
    public void saveModelBefore(AgileAiTool agileAiTool) {
        if (AgileStringUtil.isEmpty(agileAiTool.getToolStatus())) {
            agileAiTool.setToolStatus(AgileSwitchStatus.DISABLE);
        }
        if (agileAiTool.getToolCode() != null) {
            agileAiTool.setToolCode(agileAiTool.getToolCode().trim());
        }
        if (agileAiTool.getToolName() != null) {
            agileAiTool.setToolName(agileAiTool.getToolName().trim());
        }
        String toolType = agileAiTool.getToolType() == null ? null : agileAiTool.getToolType().trim();
        if (toolType != null) {
            agileAiTool.setToolType(toolType);
        }
        if ("local".equals(toolType)) {
            agileAiTool.setToolConfig(null);
            agileAiTool.setServerId(null);
            agileAiTool.setRemoteName(null);
        } else if ("http".equals(toolType)) {
            agileAiTool.setToolConfig(agileAiCryptoUtil.encrypt(agileAiTool.getToolConfig().trim()));
            agileAiTool.setServerId(null);
            agileAiTool.setRemoteName(null);
        }
    }

    @Override
    public void updateModelBefore(AgileAiTool agileAiTool) {
        AgileAiTool original = this.getById(agileAiTool.getId());
        if (original == null) {
            throw new AgileValidateException("工具不存在！");
        }
        String toolType = original.getToolType();
        if ("http".equals(toolType)) {
            String originalSummary = this.resolveConfigSummary("http", original.getToolConfig());
            if (AgileAiConfigValidator.isPlaceholder(agileAiTool.getToolConfig(), originalSummary)) {
                agileAiTool.setToolConfig(original.getToolConfig());
            } else {
                agileAiTool.setToolConfig(agileAiCryptoUtil.encrypt(agileAiTool.getToolConfig().trim()));
            }
        } else {
            agileAiTool.setToolConfig(original.getToolConfig());
        }
        agileAiTool.setToolCode(original.getToolCode());
        agileAiTool.setToolType(original.getToolType());
        agileAiTool.setServerId(original.getServerId());
        agileAiTool.setRemoteName(original.getRemoteName());
        if ("mcp".equals(toolType)) {
            agileAiTool.setToolSchema(original.getToolSchema());
        } else if (agileAiTool.getToolSchema() == null) {
            agileAiTool.setToolSchema(original.getToolSchema());
        }
        if (AgileStringUtil.isEmpty(agileAiTool.getToolStatus())) {
            agileAiTool.setToolStatus(original.getToolStatus());
        }
        if (agileAiTool.getToolName() == null) {
            agileAiTool.setToolName(original.getToolName());
        } else {
            agileAiTool.setToolName(agileAiTool.getToolName().trim());
        }
        agileAiTool.setUpdateValue();
    }

    @Override
    protected void fillTransient(AgileAiTool agileAiTool) {
        if (agileAiTool == null) {
            return;
        }
        String summary = "";
        if (AgileStringUtil.isNotEmpty(agileAiTool.getToolConfig())) {
            summary = this.resolveConfigSummary(agileAiTool.getToolType(), agileAiTool.getToolConfig());
        }
        agileAiTool.setConfigSummary(summary);
        agileAiTool.setToolConfig(null);
        if (AgileStringUtil.isNotEmpty(agileAiTool.getServerId())) {
            AgileAiMcpServer mcpServer = agileAiMcpServerMapper.selectById(agileAiTool.getServerId());
            if (mcpServer != null) {
                agileAiTool.setServerName(mcpServer.getServerName());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteModel(Serializable id) {
        agileAiAgentToolMapper.delete(new LambdaQueryWrapper<AgileAiAgentTool>()
                .eq(AgileAiAgentTool::getToolId, id));
        this.removeById(id);
        return true;
    }

    @Override
    public List<AgileAiOptionVo> selectOptions() {
        LambdaQueryWrapper<AgileAiTool> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AgileAiTool::getToolStatus, AgileSwitchStatus.ENABLE);
        queryWrapper.orderByAsc(AgileAiTool::getSort).orderByAsc(AgileAiTool::getToolCode);
        List<AgileAiTool> toolList = this.list(queryWrapper);
        List<AgileAiOptionVo> optionList = new ArrayList<>();
        if (toolList != null) {
            Map<String, String> serverNameCache = new HashMap<>();
            for (AgileAiTool tool : toolList) {
                String serverName = null;
                if (AgileStringUtil.isNotEmpty(tool.getServerId())) {
                    if (serverNameCache.containsKey(tool.getServerId())) {
                        serverName = serverNameCache.get(tool.getServerId());
                    } else {
                        AgileAiMcpServer mcpServer = agileAiMcpServerMapper.selectById(tool.getServerId());
                        serverName = mcpServer == null ? null : mcpServer.getServerName();
                        serverNameCache.put(tool.getServerId(), serverName);
                    }
                }
                optionList.add(new AgileAiOptionVo()
                        .setId(tool.getId())
                        .setCode(tool.getToolCode())
                        .setName(tool.getToolName())
                        .setType(tool.getToolType())
                        .setStatus(tool.getToolStatus())
                        .setServerId(tool.getServerId())
                        .setServerName(serverName)
                        .setDesc(tool.getToolDesc()));
            }
        }
        return optionList;
    }

    private String resolveConfigSummary(String toolType, String cipherText) {
        if (AgileStringUtil.isEmpty(cipherText)) {
            return "";
        }
        try {
            return agileAiCryptoUtil.configSummary(toolType, agileAiCryptoUtil.decrypt(cipherText));
        } catch (Exception ex) {
            logger.warn("工具配置解密失败：{}", ex.getMessage());
            return "";
        }
    }
}
