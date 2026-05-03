<template>
  <section class="surface-card">
    <div class="board-heading">
      <div>
        <p class="eyebrow">Admin Board</p>
        <h2>解析任务管理</h2>
      </div>
      <el-button plain @click="$emit('refresh')">刷新任务</el-button>
    </div>

    <el-table :data="tasks" :loading="loading" empty-text="当前没有解析任务">
      <el-table-column prop="paperTitle" label="论文标题" min-width="220" show-overflow-tooltip />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="statusTypeMap[row.status] || 'info'" round>
            {{ statusLabelMap[row.status] || row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column prop="finishedAt" label="完成时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.finishedAt) }}</template>
      </el-table-column>
      <el-table-column prop="errorMessage" label="失败原因" min-width="220" show-overflow-tooltip />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'FAILED'"
            link
            type="primary"
            :loading="retryingTaskId === row.id"
            @click="$emit('retry', row.id)"
          >
            重新解析
          </el-button>
          <span v-else class="muted-text">-</span>
        </template>
      </el-table-column>
    </el-table>
  </section>
</template>

<script setup>
defineProps({
  tasks: {
    type: Array,
    default: () => [],
  },
  loading: {
    type: Boolean,
    default: false,
  },
  retryingTaskId: {
    type: Number,
    default: null,
  },
})

defineEmits(['refresh', 'retry'])

const statusTypeMap = {
  SUCCESS: 'success',
  PROCESSING: 'warning',
  PENDING: 'info',
  FAILED: 'danger',
}

const statusLabelMap = {
  SUCCESS: '成功',
  PROCESSING: '执行中',
  PENDING: '待执行',
  FAILED: '失败',
}

function formatDateTime(value) {
  if (!value) {
    return '暂无'
  }
  return new Date(value).toLocaleString()
}
</script>

<style scoped>
.board-heading {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  margin-bottom: 18px;
}

.muted-text {
  color: var(--muted-text);
}

@media (max-width: 720px) {
  .board-heading {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
