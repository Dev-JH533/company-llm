<script setup lang="ts">
import ChatTurnItem from '../components/ChatTurnItem.vue'
import QuestionForm from '../components/QuestionForm.vue'
import { useChat } from '../composables/useChat'

const { turns, question, streaming, canAsk, ask, stop } = useChat()
</script>

<template>
  <div class="page">
    <h1 class="visually-hidden">규정 질문하기</h1>
    <div v-if="turns.length === 0" class="empty">
      <p class="lead">궁금한 규정을 질문하세요.</p>
      <p class="muted">등록된 규정에서 관련 조항을 찾아 답합니다. 질문마다 따로 답하므로 필요한 상황을 함께 적어 주세요.</p>
    </div>
    <ol v-else class="turns">
      <ChatTurnItem v-for="turn in turns" :key="turn.id" :turn="turn" />
    </ol>
    <QuestionForm v-model="question" :streaming="streaming" :can-ask="canAsk" @ask="ask" @stop="stop" />
  </div>
</template>

<style scoped>
.page {
  display: flex;
  flex: 1;
  flex-direction: column;
}

.empty {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-2);
  justify-content: center;
  padding: var(--space-8) 0;
}

.lead {
  font-size: var(--text-lg);
  font-weight: 700;
  line-height: var(--line-lg);
}

.turns {
  flex: 1;
}
</style>
