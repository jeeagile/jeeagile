<template>
  <div v-if="refs.length" class="refs-panel">
    <div class="refs-title">
      <i class="el-icon-collection"/>
      <span>知识引用（{{ refs.length }}）</span>
    </div>
    <div v-for="(ref, index) in refs" :key="index" class="ref-item">
      <div class="ref-header" @click="toggle(index)">
        <span class="ref-index">[{{ index + 1 }}]</span>
        <span class="ref-name" :title="refName(ref)">{{ refName(ref) }}</span>
        <el-tag v-if="hasChunkIndex(ref)" size="small" type="info" effect="plain">
          片段 {{ ref.chunkIndex }}
        </el-tag>
        <el-tag v-if="hasScore(ref)" size="small" type="success" effect="plain">
          相似度 {{ formatScore(ref.score) }}
        </el-tag>
        <i class="expand-icon" :class="activeIndex === index ? 'el-icon-arrow-up' : 'el-icon-arrow-down'"/>
      </div>
      <div v-show="activeIndex === index" class="ref-content">{{ ref.content || '' }}</div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'RefsPanel',
  props: {
    refs: {
      type: Array,
      default: () => []
    }
  },
  data() {
    return {
      activeIndex: -1
    }
  },
  methods: {
    toggle(index) {
      this.activeIndex = this.activeIndex === index ? -1 : index
    },
    refName(ref) {
      if (!ref) return '知识片段'
      return ref.documentName || ref.title || ref.documentId || '知识片段'
    },
    hasChunkIndex(ref) {
      return ref && ref.chunkIndex !== undefined && ref.chunkIndex !== null
    },
    hasScore(ref) {
      return ref && ref.score !== undefined && ref.score !== null
    },
    formatScore(score) {
      if (typeof score === 'number') {
        return score.toFixed(4)
      }
      const value = Number(score)
      return isNaN(value) ? String(score) : value.toFixed(4)
    }
  }
}
</script>

<style lang="scss" scoped>
.refs-panel {
  margin-top: 8px;
  padding: 8px 10px;
  background: #f4f8ff;
  border: 1px solid #d9ecff;
  border-radius: 6px;

  .refs-title {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    font-weight: 600;
    color: #409eff;
    margin-bottom: 6px;
  }

  .ref-item {
    margin-top: 4px;
  }

  .ref-header {
    display: flex;
    align-items: center;
    gap: 6px;
    cursor: pointer;
    font-size: 12px;
    color: #606266;
    padding: 2px 0;
  }

  .ref-index {
    color: #409eff;
    font-weight: 600;
  }

  .ref-name {
    max-width: 320px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    color: #303133;
  }

  .expand-icon {
    margin-left: auto;
    color: #909399;
  }

  .ref-content {
    margin-top: 4px;
    padding: 8px;
    background: #fff;
    border: 1px solid #e4e7ed;
    border-radius: 4px;
    font-size: 12px;
    line-height: 1.6;
    color: #303133;
    white-space: pre-wrap;
    word-break: break-all;
    max-height: 220px;
    overflow: auto;
  }
}
</style>
