<template>
  <section class="graph-panel">
    <div class="graph-header">
      <div>
        <p class="eyebrow">Citation Graph</p>
        <h3>引用图谱</h3>
      </div>
      <span class="graph-note">当前仅展示已校验成功的显式引用关系。</span>
    </div>

    <el-empty
      v-if="!graph || !graph.nodes || graph.nodes.length === 0"
      description="当前资料还没有图谱数据，通常是因为参考文献尚未匹配成功。"
    />

    <div v-else class="graph-canvas">
      <svg :viewBox="`0 0 960 ${canvasHeight}`" preserveAspectRatio="xMidYMid meet">
        <defs>
          <marker id="arrow-head" markerWidth="8" markerHeight="8" refX="7" refY="3.5" orient="auto">
            <polygon points="0 0, 8 3.5, 0 7" fill="#355b46" />
          </marker>
        </defs>

        <line
          v-for="edge in edgeSegments"
          :key="`${edge.sourcePaperId}-${edge.targetPaperId}`"
          :x1="edge.x1"
          :y1="edge.y1"
          :x2="edge.x2"
          :y2="edge.y2"
          stroke="#355b46"
          stroke-width="2.4"
          stroke-linecap="round"
          marker-end="url(#arrow-head)"
          opacity="0.85"
        />

        <g v-for="node in layoutNodes" :key="node.paperId" :transform="`translate(${node.x - 120}, ${node.y - 36})`">
          <rect
            width="240"
            height="72"
            rx="20"
            :fill="node.highlighted ? '#355b46' : '#f7f3e8'"
            :stroke="node.highlighted ? '#355b46' : '#c7d2c4'"
            stroke-width="2"
          />
          <text
            x="18"
            y="30"
            :fill="node.highlighted ? '#f8fbf6' : '#243126'"
            font-size="16"
            font-weight="700"
          >
            {{ truncateTitle(node.title) }}
          </text>
          <text
            x="18"
            y="54"
            :fill="node.highlighted ? '#dfe9df' : '#5d6d60'"
            font-size="13"
          >
            {{ node.publicationYear || '年份未知' }}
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
    positionedNodes.push({ ...centerNode, x: 480, y: canvasHeight.value / 2 })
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
        x1: sourceNode.x + 120,
        y1: sourceNode.y,
        x2: targetNode.x - 120,
        y2: targetNode.y,
      }
    })
    .filter(Boolean)
})

function truncateTitle(title) {
  if (!title) {
    return '未命名资料'
  }
  return title.length > 26 ? `${title.slice(0, 25)}…` : title
}
</script>

<style scoped>
.graph-panel {
  display: grid;
  gap: 18px;
}

.graph-header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

.graph-header h3 {
  margin: 0;
  font-size: 1.24rem;
}

.graph-note {
  color: var(--muted-text);
}

.graph-canvas {
  width: 100%;
  overflow-x: auto;
  border-radius: 24px;
  background:
    radial-gradient(circle at top left, rgba(240, 212, 116, 0.18), transparent 36%),
    linear-gradient(180deg, rgba(247, 245, 236, 0.85), rgba(234, 242, 230, 0.9));
  border: 1px solid rgba(44, 82, 65, 0.1);
  padding: 18px;
}

.graph-canvas svg {
  width: 100%;
  min-width: 820px;
}

@media (max-width: 820px) {
  .graph-header {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
