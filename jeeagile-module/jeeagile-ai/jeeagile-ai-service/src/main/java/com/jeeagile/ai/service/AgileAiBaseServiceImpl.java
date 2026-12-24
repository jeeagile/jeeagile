package com.jeeagile.ai.service;

import com.jeeagile.frame.entity.AgileModel;
import com.jeeagile.frame.mapper.AgileBaseMapper;
import com.jeeagile.frame.page.AgilePage;
import com.jeeagile.frame.page.AgilePageable;
import com.jeeagile.frame.service.AgileBaseServiceImpl;

import java.io.Serializable;
import java.util.List;

/**
 * @author JeeAgile
 * @description AI 平台 Service 基类（分页大小限制 + 展示字段回填）
 */
public abstract class AgileAiBaseServiceImpl<M extends AgileBaseMapper<T>, T extends AgileModel> extends AgileBaseServiceImpl<M, T> {
    /**
     * 单页最大记录数
     */
    public static final int MAX_PAGE_SIZE = 200;

    /**
     * 限制分页大小在 1~200 之间
     */
    public static int clampPageSize(int pageSize) {
        return Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public AgilePage<T> selectPage(AgilePageable<?> agilePageable) {
        if (agilePageable == null) {
            agilePageable = new AgilePageable<>();
        }
        AgilePage<T> agilePage = new AgilePage<>(agilePageable.getCurrentPage(), clampPageSize(agilePageable.getPageSize()));
        AgilePage<T> result = this.page(agilePage, this.queryWrapper((T) agilePageable.getQueryCond()));
        if (result != null) {
            this.fillTransientBatch(result.getRecords());
        }
        return result;
    }

    @Override
    public T selectModel(Serializable id) {
        T model = this.getById(id);
        if (model != null) {
            this.fillTransient(model);
        }
        return model;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public List<T> selectList() {
        List<T> list = this.list(this.queryWrapper(null));
        this.fillTransientBatch(list);
        return list;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public List<T> selectList(T agileModel) {
        List<T> list = this.list(this.queryWrapper(agileModel));
        this.fillTransientBatch(list);
        return list;
    }

    /**
     * 单条记录展示字段回填
     */
    protected void fillTransient(T model) {
        // default ignored
    }

    /**
     * 批量记录展示字段回填（子类可覆写以避免 N+1）
     */
    protected void fillTransientBatch(List<T> records) {
        if (records == null) {
            return;
        }
        for (T record : records) {
            this.fillTransient(record);
        }
    }
}
