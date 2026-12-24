package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jeeagile.ai.entity.AgileAiProvider;
import com.jeeagile.ai.mapper.AgileAiProviderMapper;
import com.jeeagile.ai.util.AgileAiConfigValidator;
import com.jeeagile.ai.util.AgileAiCryptoUtil;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.core.constants.AgileSwitchStatus;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.util.AgileStringUtil;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 模型供应商 Service 实现
 */
@AgileService
public class AgileAiProviderServiceImpl extends AgileAiBaseServiceImpl<AgileAiProviderMapper, AgileAiProvider> implements IAgileAiProviderService {
    @Autowired
    private AgileAiCryptoUtil agileAiCryptoUtil;

    @Override
    public LambdaQueryWrapper<AgileAiProvider> queryWrapper(AgileAiProvider agileAiProvider) {
        LambdaQueryWrapper<AgileAiProvider> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiProvider != null) {
            if (AgileStringUtil.isNotEmpty(agileAiProvider.getProviderCode())) {
                lambdaQueryWrapper.like(AgileAiProvider::getProviderCode, agileAiProvider.getProviderCode());
            }
            if (AgileStringUtil.isNotEmpty(agileAiProvider.getProviderName())) {
                lambdaQueryWrapper.like(AgileAiProvider::getProviderName, agileAiProvider.getProviderName());
            }
            if (AgileStringUtil.isNotEmpty(agileAiProvider.getProviderType())) {
                lambdaQueryWrapper.eq(AgileAiProvider::getProviderType, agileAiProvider.getProviderType());
            }
            if (AgileStringUtil.isNotEmpty(agileAiProvider.getProviderStatus())) {
                lambdaQueryWrapper.eq(AgileAiProvider::getProviderStatus, agileAiProvider.getProviderStatus());
            }
        }
        lambdaQueryWrapper.orderByAsc(AgileAiProvider::getSort).orderByAsc(AgileAiProvider::getProviderCode);
        return lambdaQueryWrapper;
    }

    @Override
    public void validateModel(AgileAiProvider agileAiProvider) {
        LambdaQueryWrapper<AgileAiProvider> queryWrapper = new LambdaQueryWrapper<>();
        if (AgileStringUtil.isNotEmpty(agileAiProvider.getId())) {
            queryWrapper.ne(AgileAiProvider::getId, agileAiProvider.getId());
        }
        queryWrapper.eq(AgileAiProvider::getProviderCode, agileAiProvider.getProviderCode() == null ? null : agileAiProvider.getProviderCode().trim());
        if (this.count(queryWrapper) > 0) {
            throw new AgileValidateException("供应商编码已存在！");
        }
        if (AgileStringUtil.isEmpty(agileAiProvider.getId()) && AgileStringUtil.isEmpty(agileAiProvider.getApiKey())) {
            throw new AgileValidateException("API Key不能为空！");
        }
    }

    @Override
    public void saveModelBefore(AgileAiProvider agileAiProvider) {
        if (AgileStringUtil.isEmpty(agileAiProvider.getProviderStatus())) {
            agileAiProvider.setProviderStatus(AgileSwitchStatus.DISABLE);
        }
        if (agileAiProvider.getProviderCode() != null) {
            agileAiProvider.setProviderCode(agileAiProvider.getProviderCode().trim());
        }
        if (agileAiProvider.getProviderName() != null) {
            agileAiProvider.setProviderName(agileAiProvider.getProviderName().trim());
        }
        agileAiProvider.setApiKey(agileAiCryptoUtil.encrypt(agileAiProvider.getApiKey().trim()));
    }

    @Override
    public void updateModelBefore(AgileAiProvider agileAiProvider) {
        AgileAiProvider original = this.getById(agileAiProvider.getId());
        if (original == null) {
            throw new AgileValidateException("供应商不存在！");
        }
        String originalMask = decryptMask(original.getApiKey());
        if (AgileAiConfigValidator.isPlaceholder(agileAiProvider.getApiKey(), originalMask)) {
            agileAiProvider.setApiKey(original.getApiKey());
        } else {
            agileAiProvider.setApiKey(agileAiCryptoUtil.encrypt(agileAiProvider.getApiKey().trim()));
        }
        if (AgileStringUtil.isEmpty(agileAiProvider.getProviderStatus())) {
            agileAiProvider.setProviderStatus(original.getProviderStatus());
        }
        if (agileAiProvider.getProviderCode() == null) {
            agileAiProvider.setProviderCode(original.getProviderCode());
        } else {
            agileAiProvider.setProviderCode(agileAiProvider.getProviderCode().trim());
        }
        if (agileAiProvider.getProviderName() == null) {
            agileAiProvider.setProviderName(original.getProviderName());
        } else {
            agileAiProvider.setProviderName(agileAiProvider.getProviderName().trim());
        }
        agileAiProvider.setUpdateValue();
    }

    @Override
    protected void fillTransient(AgileAiProvider agileAiProvider) {
        if (agileAiProvider == null) {
            return;
        }
        agileAiProvider.setApiKeyMask(decryptMask(agileAiProvider.getApiKey()));
        agileAiProvider.setApiKey(null);
    }

    @Override
    public List<AgileAiOptionVo> selectOptions() {
        LambdaQueryWrapper<AgileAiProvider> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AgileAiProvider::getProviderStatus, AgileSwitchStatus.ENABLE);
        queryWrapper.orderByAsc(AgileAiProvider::getSort).orderByAsc(AgileAiProvider::getProviderCode);
        List<AgileAiProvider> providerList = this.list(queryWrapper);
        List<AgileAiOptionVo> optionList = new ArrayList<>();
        if (providerList != null) {
            for (AgileAiProvider provider : providerList) {
                optionList.add(new AgileAiOptionVo()
                        .setId(provider.getId())
                        .setCode(provider.getProviderCode())
                        .setName(provider.getProviderName())
                        .setType(provider.getProviderType())
                        .setStatus(provider.getProviderStatus())
                        .setDesc(provider.getProviderDesc()));
            }
        }
        return optionList;
    }

    private String decryptMask(String cipherText) {
        if (AgileStringUtil.isEmpty(cipherText)) {
            return "";
        }
        try {
            return agileAiCryptoUtil.mask(agileAiCryptoUtil.decrypt(cipherText));
        } catch (Exception ex) {
            logger.warn("API Key解密失败：{}", ex.getMessage());
            return "";
        }
    }
}
