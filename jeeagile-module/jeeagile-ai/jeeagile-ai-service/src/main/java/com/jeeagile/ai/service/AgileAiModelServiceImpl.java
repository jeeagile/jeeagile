package com.jeeagile.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jeeagile.ai.entity.AgileAiModel;
import com.jeeagile.ai.mapper.AgileAiModelMapper;
import com.jeeagile.ai.mapper.AgileAiProviderMapper;
import com.jeeagile.ai.util.AgileAiConfigValidator;
import com.jeeagile.ai.vo.AgileAiOptionVo;
import com.jeeagile.core.constants.AgileSwitchStatus;
import com.jeeagile.core.constants.AgileYesNo;
import com.jeeagile.core.exception.AgileValidateException;
import com.jeeagile.core.protocol.annotation.AgileService;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.util.AgileStringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 模型 Service 实现
 */
@AgileService
public class AgileAiModelServiceImpl extends AgileAiBaseServiceImpl<AgileAiModelMapper, AgileAiModel> implements IAgileAiModelService {
    @Autowired
    private AgileAiProviderMapper agileAiProviderMapper;

    @Override
    public LambdaQueryWrapper<AgileAiModel> queryWrapper(AgileAiModel agileAiModel) {
        LambdaQueryWrapper<AgileAiModel> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (agileAiModel != null) {
            if (AgileStringUtil.isNotEmpty(agileAiModel.getModelName())) {
                lambdaQueryWrapper.like(AgileAiModel::getModelName, agileAiModel.getModelName());
            }
            if (AgileStringUtil.isNotEmpty(agileAiModel.getModelCode())) {
                lambdaQueryWrapper.like(AgileAiModel::getModelCode, agileAiModel.getModelCode());
            }
            if (AgileStringUtil.isNotEmpty(agileAiModel.getProviderId())) {
                lambdaQueryWrapper.eq(AgileAiModel::getProviderId, agileAiModel.getProviderId());
            }
            if (AgileStringUtil.isNotEmpty(agileAiModel.getModelType())) {
                lambdaQueryWrapper.eq(AgileAiModel::getModelType, agileAiModel.getModelType());
            }
            if (AgileStringUtil.isNotEmpty(agileAiModel.getModelStatus())) {
                lambdaQueryWrapper.eq(AgileAiModel::getModelStatus, agileAiModel.getModelStatus());
            }
            if (AgileStringUtil.isNotEmpty(agileAiModel.getModelDefault())) {
                lambdaQueryWrapper.eq(AgileAiModel::getModelDefault, agileAiModel.getModelDefault());
            }
        }
        lambdaQueryWrapper.orderByAsc(AgileAiModel::getSort).orderByAsc(AgileAiModel::getModelCode);
        return lambdaQueryWrapper;
    }

    @Override
    public void validateModel(AgileAiModel agileAiModel) {
        String providerId = agileAiModel.getProviderId() == null ? null : agileAiModel.getProviderId().trim();
        if (AgileStringUtil.isEmpty(providerId) || agileAiProviderMapper.selectById(providerId) == null) {
            throw new AgileValidateException("供应商不存在！");
        }
        String modelType = agileAiModel.getModelType() == null ? null : agileAiModel.getModelType().trim();
        if (modelType == null || !AgileAiConfigValidator.MODEL_TYPES.contains(modelType)) {
            throw new AgileValidateException("模型类型非法！");
        }
        if (agileAiModel.getDimension() != null && (agileAiModel.getDimension() < 1 || agileAiModel.getDimension() > 2000)) {
            throw new AgileValidateException("向量维度必须在1~2000之间！");
        }
        LambdaQueryWrapper<AgileAiModel> queryWrapper = new LambdaQueryWrapper<>();
        if (AgileStringUtil.isNotEmpty(agileAiModel.getId())) {
            queryWrapper.ne(AgileAiModel::getId, agileAiModel.getId());
        }
        queryWrapper.eq(AgileAiModel::getProviderId, providerId);
        if (AgileStringUtil.isNotEmpty(agileAiModel.getModelCode())) {
            queryWrapper.eq(AgileAiModel::getModelCode, agileAiModel.getModelCode().trim());
        }
        if (this.count(queryWrapper) > 0) {
            throw new AgileValidateException("模型编码已存在！");
        }
    }

    @Override
    public void saveModelBefore(AgileAiModel agileAiModel) {
        if (AgileStringUtil.isEmpty(agileAiModel.getModelDefault())) {
            agileAiModel.setModelDefault(AgileYesNo.NO);
        }
        if (AgileStringUtil.isEmpty(agileAiModel.getModelStatus())) {
            agileAiModel.setModelStatus(AgileSwitchStatus.DISABLE);
        }
        if (agileAiModel.getProviderId() != null) {
            agileAiModel.setProviderId(agileAiModel.getProviderId().trim());
        }
        if (agileAiModel.getModelCode() != null) {
            agileAiModel.setModelCode(agileAiModel.getModelCode().trim());
        }
        if (agileAiModel.getModelName() != null) {
            agileAiModel.setModelName(agileAiModel.getModelName().trim());
        }
        if (agileAiModel.getModelType() != null) {
            agileAiModel.setModelType(agileAiModel.getModelType().trim());
        }
    }

    @Override
    public void saveModelAfter(AgileAiModel agileAiModel) {
        if (AgileYesNo.YES.equals(agileAiModel.getModelDefault())) {
            this.clearOtherDefaults(agileAiModel);
        }
    }

    @Override
    public void updateModelBefore(AgileAiModel agileAiModel) {
        AgileAiModel original = this.getById(agileAiModel.getId());
        if (original == null) {
            throw new AgileValidateException("模型不存在！");
        }
        if (AgileStringUtil.isEmpty(agileAiModel.getModelDefault())) {
            agileAiModel.setModelDefault(original.getModelDefault());
        }
        if (AgileStringUtil.isEmpty(agileAiModel.getModelStatus())) {
            agileAiModel.setModelStatus(original.getModelStatus());
        }
        if (agileAiModel.getProviderId() == null) {
            agileAiModel.setProviderId(original.getProviderId());
        } else {
            agileAiModel.setProviderId(agileAiModel.getProviderId().trim());
        }
        if (agileAiModel.getModelType() == null) {
            agileAiModel.setModelType(original.getModelType());
        } else {
            agileAiModel.setModelType(agileAiModel.getModelType().trim());
        }
        if (agileAiModel.getModelCode() == null) {
            agileAiModel.setModelCode(original.getModelCode());
        } else {
            agileAiModel.setModelCode(agileAiModel.getModelCode().trim());
        }
        if (agileAiModel.getModelName() == null) {
            agileAiModel.setModelName(original.getModelName());
        } else {
            agileAiModel.setModelName(agileAiModel.getModelName().trim());
        }
        agileAiModel.setUpdateValue();
    }

    @Override
    public boolean updateModelAfter(AgileAiModel agileAiModel, boolean updateFlag) {
        if (updateFlag && AgileYesNo.YES.equals(agileAiModel.getModelDefault())) {
            this.clearOtherDefaults(agileAiModel);
        }
        return updateFlag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean setDefault(Serializable id) {
        AgileAiModel agileAiModel = this.getById(id);
        if (agileAiModel == null) {
            throw new AgileValidateException("模型不存在！");
        }
        String userId = AgileSecurityContext.getUserId();
        Date now = new Date();
        LambdaUpdateWrapper<AgileAiModel> clearWrapper = new LambdaUpdateWrapper<>();
        clearWrapper.eq(AgileAiModel::getModelType, agileAiModel.getModelType());
        clearWrapper.ne(AgileAiModel::getId, agileAiModel.getId());
        clearWrapper.eq(AgileAiModel::getModelDefault, AgileYesNo.YES);
        clearWrapper.set(AgileAiModel::getModelDefault, AgileYesNo.NO);
        clearWrapper.set(AgileAiModel::getUpdateUser, userId);
        clearWrapper.set(AgileAiModel::getUpdateTime, now);
        this.update(clearWrapper);
        LambdaUpdateWrapper<AgileAiModel> setWrapper = new LambdaUpdateWrapper<>();
        setWrapper.eq(AgileAiModel::getId, agileAiModel.getId());
        setWrapper.set(AgileAiModel::getModelDefault, AgileYesNo.YES);
        setWrapper.set(AgileAiModel::getUpdateUser, userId);
        setWrapper.set(AgileAiModel::getUpdateTime, now);
        return this.update(setWrapper);
    }

    @Override
    public List<AgileAiOptionVo> selectOptions(String modelType) {
        LambdaQueryWrapper<AgileAiModel> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AgileAiModel::getModelStatus, AgileSwitchStatus.ENABLE);
        if (AgileStringUtil.isNotEmpty(modelType)) {
            queryWrapper.eq(AgileAiModel::getModelType, modelType.trim());
        }
        queryWrapper.orderByAsc(AgileAiModel::getSort).orderByAsc(AgileAiModel::getModelCode);
        List<AgileAiModel> modelList = this.list(queryWrapper);
        List<AgileAiOptionVo> optionList = new ArrayList<>();
        if (modelList != null) {
            for (AgileAiModel model : modelList) {
                optionList.add(new AgileAiOptionVo()
                        .setId(model.getId())
                        .setCode(model.getModelCode())
                        .setName(model.getModelName())
                        .setType(model.getModelType())
                        .setStatus(model.getModelStatus())
                        .setDesc(model.getModelDesc()));
            }
        }
        return optionList;
    }

    /**
     * 清除同类型其他模型的默认标记
     */
    private void clearOtherDefaults(AgileAiModel agileAiModel) {
        LambdaUpdateWrapper<AgileAiModel> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AgileAiModel::getModelType, agileAiModel.getModelType());
        if (AgileStringUtil.isNotEmpty(agileAiModel.getId())) {
            updateWrapper.ne(AgileAiModel::getId, agileAiModel.getId());
        }
        updateWrapper.eq(AgileAiModel::getModelDefault, AgileYesNo.YES);
        updateWrapper.set(AgileAiModel::getModelDefault, AgileYesNo.NO);
        updateWrapper.set(AgileAiModel::getUpdateUser, AgileSecurityContext.getUserId());
        updateWrapper.set(AgileAiModel::getUpdateTime, new Date());
        this.update(updateWrapper);
    }
}
