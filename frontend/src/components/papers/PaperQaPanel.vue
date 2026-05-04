<template>
  <section class="qa-grid">
    <div class="panel pad">
      <h2>问答</h2>
      <textarea
        v-model="question"
        class="toolbar-textarea"
        placeholder="例如：这篇资料的核心方法是什么？它与被引用论文相比有什么差异？"
      ></textarea>

      <div class="toolbar qa-toolbar">
        <div class="scope-field">
          <select v-model="scope" class="toolbar-select">
            <option value="CURRENT_PAPER">当前资料</option>
            <option value="RELATED_PAPERS">关联资料</option>
            <option value="ENTIRE_LIBRARY">全库问答</option>
          </select>
        </div>
        <button class="app-btn" type="button" :disabled="loading" @click="submitQuestion">
          {{ loading ? '提交中' : '发送' }}
        </button>
      </div>

      <div v-if="answer" class="message answer-box">
        <h3>回答</h3>
        <p>{{ answer.answer }}</p>
      </div>

      <div v-if="answer?.evidences?.length" class="evidence">
        <div
          v-for="evidence in answer.evidences"
          :key="`${evidence.paperId}-${evidence.pageNo}-${evidence.score}`"
          class="evidence-item"
        >
          <strong>{{ evidence.paperTitle }}</strong>
          <p class="meta">
            {{ evidence.sectionTitle || '正文切片' }}
            <span v-if="evidence.pageNo"> · 第 {{ evidence.pageNo }} 页</span>
            · 相关度 {{ evidence.score.toFixed(2) }}
          </p>
          <p>{{ evidence.excerpt }}</p>
        </div>
      </div>
    </div>

    <aside class="panel pad">
      <h2>问答范围</h2>
      <p class="desc">回答会尽量附带证据来源。前端至少展示论文标题、页码或章节、相关文本片段。</p>
      <div class="tags">
        <span class="tag-chip primary">当前资料</span>
        <span class="tag-chip">关联资料</span>
        <span class="tag-chip">全库</span>
      </div>
    </aside>
  </section>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'

const props = defineProps({
  paper: {
    type: Object,
    default: null,
  },
  answer: {
    type: Object,
    default: null,
  },
  loading: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['submit'])

const scope = ref('CURRENT_PAPER')
const question = ref('')

watch(
  () => props.paper?.id,
  () => {
    scope.value = 'CURRENT_PAPER'
    question.value = ''
  },
)

function submitQuestion() {
  if (!question.value.trim()) {
    ElMessage.warning('请输入问题')
    return
  }

  emit('submit', {
    scope: scope.value,
    question: question.value.trim(),
  })
}
</script>

<style scoped>
.qa-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 12px;
}

.qa-toolbar {
  justify-content: space-between;
}

.scope-field {
  min-width: 190px;
}

.message {
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fff;
}

.answer-box p,
.evidence-item p {
  margin: 0;
  line-height: 1.75;
  color: var(--text-soft);
}

.evidence {
  display: grid;
  gap: 8px;
}

.evidence-item {
  padding: 8px 10px;
  border-left: 3px solid #cbd5df;
  background: #fbfaf8;
}

@media (max-width: 1160px) {
  .qa-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .qa-toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .scope-field {
    width: 100%;
  }
}
</style>
