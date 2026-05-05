<template>
  <section class="graph-panel">
    <div class="graph-header">
      <div>
        <h2>引用图谱</h2>
        <p class="desc">当前仅展示已校验成功的显式引用关系。</p>
      </div>
      <span class="tag-chip primary">中心论文 + 邻接节点</span>
    </div>

    <div v-if="!graph || !graph.nodes || graph.nodes.length === 0" class="empty-card">
      当前资料还没有图谱数据，通常是因为参考文献尚未匹配成功。
    </div>

    <div v-else class="graph-canvas">
      <svg :viewBox="`0 0 960 ${canvasHeight}`" preserveAspectRatio="xMidYMid meet">
        <defs>
          <marker id="arrow-head" markerWidth="8" markerHeight="8" refX="7" refY="3.5" orient="auto">
            <polygon points="0 0, 8 3.5, 0 7" fill="#9fb2c2" />
          </marker>
        </defs>

        <line
          v-for="edge in edgeSegments"
          :key="`${edge.sourcePaperId}-${edge.targetPaperId}`"
          :x1="edge.x1"
          :y1="edge.y1"
          :x2="edge.x2"
          :y2="edge.y2"
          stroke="#9fb2c2"
          stroke-width="2"
          stroke-linecap="round"
          marker-end="url(#arrow-head)"
        />

        <g v-for="node in layoutNodes" :key="node.paperId" :transform="`translate(${node.x - 90}, ${node.y - 34})`">
          <rect
            :width="node.highlighted ? 200 : 180"
            height="68"
            rx="9"
            :fill="node.highlighted ? '#eef4f9' : '#ffffff'"
            :stroke="node.highlighted ? '#a9bed0' : '#d8d5cc'"
            stroke-width="1.5"
          />
          <text x="12" y="28" fill="#202124" font-size="13" font-weight="700">
            {{ truncateTitle(node.title) }}
          </text>
          <text x="12" y="48" fill="#6b7280" font-size="12">
            {{ node.publicationYear || '年份未知' }}
            <tspan v-if="node.highlighted"> · 当前论文</tspan>
          </text>
        </g>
      </svg>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  graph: {
    type: Object,
    default: null,
  },
})

const incomingIds = computed(() => {
  const ids = new Set()
  props.graph?.edges?.forEach((edge) => {
    if (edge.targetPaperId === props.graph.centerPaperId) {
      ids.add(edge.sourcePaperId)
    }
  })
  return ids
})

const outgoingIds = computed(() => {
  const ids = new Set()
  props.graph?.edges?.forEach((edge) => {
    if (edge.sourcePaperId === props.graph.centerPaperId) {
      ids.add(edge.targetPaperId)
    }
  })
  return ids
})

const canvasHeight = computed(() => {
  const sideCount = Math.max(incomingIds.value.size, outgoingIds.value.size, 1)
  return Math.max(340, sideCount * 110 + 120)
})

const layoutNodes = computed(() => {
  if (!props.graph?.nodes?.length) {
    return []
  }

  const centerNode = props.graph.nodes.find((node) => node.paperId === props.graph.centerPaperId)
  const incomingNodes = props.graph.nodes.filter((node) => incomingIds.value.has(node.paperId))
  const outgoingNodes = props.graph.nodes.filter((node) => outgoingIds.value.has(node.paperId))

  const positionedNodes = []
  incomingNodes.forEach((node, index) => {
    positionedNodes.push({ ...node, x: 190, y: 90 + index * 110 })
  })
  if (centerNode) {
    positionedNodes.push({ ...centerNode, x: 480, y: canvasHeight.value / 2, highlighted: true })
  }
  outgoingNodes.forEach((node, index) => {
    positionedNodes.push({ ...node, x: 770, y: 90 + index * 110 })
  })
  return positionedNodes
})

const edgeSegments = computed(() => {
  const nodeMap = new Map(layoutNodes.value.map((node) => [node.paperId, node]))
  return (props.graph?.edges || [])
    .map((edge) => {
      const sourceNode = nodeMap.get(edge.sourcePaperId)
      const targetNode = nodeMap.get(edge.targetPaperId)
      if (!sourceNode || !targetNode) {
        return null
      }
      return {
        ...edge,
        x1: sourceNode.x + (sourceNode.highlighted ? 90 : 80),
        y1: sourceNode.y,
        x2: targetNode.x - (targetNode.highlighted ? 90 : 80),
        y2: targetNode.y,
      }
    })
    .filter(Boolean)
})

function truncateTitle(title) {
  if (!title) {
    return '未命名资料'
  }
  return title.length > 28 ? `${title.slice(0, 27)}...` : title
}
</script>

<style scoped>
.graph-panel {
  display: grid;
  gap: 14px;
}

.graph-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.graph-canvas {
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background:
    linear-gradient(#efede8 1px, transparent 1px),
    linear-gradient(90deg, #efede8 1px, transparent 1px),
    #fff;
  background-size: 32px 32px;
  overflow-x: auto;
}

.graph-canvas svg {
  width: 100%;
  min-width: 820px;
}

@media (max-width: 840px) {
  .graph-header {
    flex-direction: column;
  }
}
</style>
