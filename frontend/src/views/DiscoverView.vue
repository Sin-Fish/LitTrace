<template>
  <div class="page-stack">
    <header class="page-header">
      <div>
        <h1>推荐发现</h1>
        <p class="desc">第一版只做轻量占位。名称上用“可能相关”，不要过早强调智能推荐。</p>
      </div>
      <span class="route-pill">/discover</span>
    </header>

    <div class="discover-grid">
      <section class="panel">
        <div class="panel-head">
          <div>
            <h2>可能相关</h2>
            <small>mock</small>
          </div>
        </div>

        <div class="recommendation-list">
          <article v-for="item in recommendationCards" :key="item.title" class="recommendation-card">
            <div class="recommendation-top">
              <span class="tag-chip primary">{{ item.kind }}</span>
              <span class="meta">{{ item.source }}</span>
            </div>
            <h3>{{ item.title }}</h3>
            <p>{{ item.reason }}</p>
            <button class="app-btn ghost" type="button" @click="goLibrary">回到资料库继续查看资料</button>
          </article>
        </div>
      </section>

      <aside class="empty-card side-note">
        <h2>推荐接口预留</h2>
        <p>
          后端可以先返回空数组：<code>GET /api/recommendations</code>。等标签、引用关系、阅读行为稳定后，再接主题相似度或引用扩展。
        </p>
        <div class="tags">
          <span class="tag-chip primary">关键词</span>
          <span class="tag-chip">引用扩展</span>
          <span class="tag-chip">相似论文</span>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import { listPapers } from '@/api/papers'

const router = useRouter()
const papers = ref([])

const themeSeeds = computed(() => {
  const seen = new Set()
  const seeds = []

  papers.value.forEach((paper) => {
    ;(paper.keywords || []).forEach((keyword) => {
      const normalized = (keyword || '').trim()
      if (!normalized || seen.has(normalized)) {
        return
      }
      seen.add(normalized)
      seeds.push(normalized)
    })
  })

  return seeds.slice(0, 6)
})

const recommendationCards = computed(() => {
  if (themeSeeds.value.length === 0) {
    return [
      {
        kind: '占位推荐',
        source: '等待资料库内容',
        title: '先上传几篇论文，再生成更贴近主题的推荐列表',
        reason: '这里后续可以按关键词、作者、研究方向或引用网络生成真实推荐结果。',
      },
    ]
  }

  return themeSeeds.value.map((seed, index) => ({
    kind: index % 2 === 0 ? '推荐论文' : '推荐图书',
    source: `资料库主题 · ${seed}`,
    title: index % 2 === 0 ? `围绕 "${seed}" 继续扩展相关论文` : `围绕 "${seed}" 补一条综述或方法书单`,
    reason: `当前资料库已经出现 "${seed}" 主题，后续可接外部检索、推荐算法或规则引擎，把占位推荐替换成真实结果。`,
  }))
})

onMounted(async () => {
  const response = await listPapers({ page: 0, size: 24 })
  papers.value = response.items
})

function goLibrary() {
  router.push({ name: 'library' })
}
</script>

<style scoped>
.discover-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 14px;
}

.recommendation-list {
  display: grid;
  gap: 12px;
  padding: 14px;
}

.recommendation-card {
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fff;
  display: grid;
  gap: 10px;
}

.recommendation-card h3 {
  margin: 0;
  font-size: 15px;
}

.recommendation-card p {
  margin: 0;
  color: var(--muted);
  line-height: 1.65;
}

.recommendation-top {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  align-items: center;
}

.side-note {
  text-align: left;
}

.side-note h2 {
  margin-bottom: 8px;
}

.side-note p {
  margin: 0;
  color: var(--muted);
  line-height: 1.65;
}

@media (max-width: 1160px) {
  .discover-grid {
    grid-template-columns: 1fr;
  }
}
</style>
