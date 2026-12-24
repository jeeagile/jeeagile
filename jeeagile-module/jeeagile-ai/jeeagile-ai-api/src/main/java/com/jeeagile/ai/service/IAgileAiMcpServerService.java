package com.jeeagile.ai.service;

import com.jeeagile.ai.entity.AgileAiMcpServer;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.ai.vo.AgileAiSyncResultVo;
import com.jeeagile.ai.vo.AgileAiSyncToolVo;
import com.jeeagile.frame.service.IAgileBaseService;

import java.io.Serializable;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI MCP 服务 Service 接口
 */
public interface IAgileAiMcpServerService extends IAgileBaseService<AgileAiMcpServer> {
    /**
     * 查询启用的 MCP 服务下拉选项
     */
    List<AgileAiOptionVo> selectOptions();

    /**
     * 保存同步工具（按 (server_id, remote_name) upsert，缺失工具停用不删除）
     */
    AgileAiSyncResultVo saveSyncTools(Serializable id, List<AgileAiSyncToolVo> tools);
}
