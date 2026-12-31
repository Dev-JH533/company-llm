<script setup lang="ts">
import { onMounted, useTemplateRef } from 'vue'
import SourceList from './SourceList.vue'
import type { ChatTurn } from '../types/chat'

defineProps<{ turn: ChatTurn }>()
const item = useTemplateRef('item')

// 새 질문이 화면 위쪽에 오게 한다. 답변이 길어져도 읽던 위치는 움직이지 않는다
onMounted(() => item.value?.scrollIntoView({ block: 'start' }))
</script>

<template>
  <li ref="item" class="turn">
    <h2 class="question plain-text">{{ turn.question }}</h2>
    <div class="columns">
      <section class="column" :aria-busy="turn.status === 'streaming'">
        <h3 class="small muted">답변</h3>
        <p v-if="turn.answer" class="plain-text">{{ turn.answer }}</p>
        <div role="status">
          <p v-if="turn.status === 'streaming' && !turn.answer" class="muted">관련 조항을 찾고 있습니다.</p>
          <p v-else-if="turn.status === 'stopped'" class="muted">답변을 중지했습니다.</p>
          <p v-else-if="turn.status === 'failed'" class="danger">{{ turn.error }}</p>
        </div>
      </section>
      <section class="column">
        <h3 class="small muted">근거 조문</h3>
        <SourceList v-if="turn.sources.length > 0" :sources="turn.sources" />
        <p v-else-if="turn.status === 'streaming'" class="muted">답변이 끝나면 표시합니다.</p>
        <p v-else class="muted">표시할 조문이 없습니다.</p>
      </section>
    </div>
  </li>
</template>

<style scoped>
.turn {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-7) 0;
}

.turn + .turn {
  border-top: var(--border-width) solid var(--color-line);
}

/* 마지막 질문이 화면 위쪽까지 올라올 공간을 둔다. 8rem은 아래 입력 영역의 높이다 */
.turn + .turn:last-child {
  min-height: calc(100dvh - 8rem);
}

.question {
  font-size: var(--text-lg);
  line-height: var(--line-lg);
}

.columns {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: var(--space-7);
}

.column {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}

@media (width < 768px) {
  .columns {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-6);
  }
}
</style>
