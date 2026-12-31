<script setup lang="ts">
import { MAX_QUESTION_LENGTH } from '../composables/useChat'

defineProps<{ streaming: boolean, canAsk: boolean }>()
const emit = defineEmits<{ ask: [], stop: [] }>()
const question = defineModel<string>({ required: true })

/** Enter로 보내고 Shift+Enter로 줄을 바꾼다. 한글을 조합하는 중에 누른 Enter는 글자를 확정하는 키라서 보내지 않는다. */
function onEnter(event: KeyboardEvent) {
  if (event.shiftKey || event.isComposing) return
  event.preventDefault()
  emit('ask')
}
</script>

<template>
  <form class="form" @submit.prevent="emit('ask')">
    <div class="row">
      <label for="question" class="visually-hidden">질문</label>
      <textarea
        id="question"
        v-model="question"
        class="field input"
        rows="1"
        :maxlength="MAX_QUESTION_LENGTH"
        placeholder="예: 수습기간은 얼마인가요?"
        @keydown.enter="onEnter"
      />
      <button v-if="streaming" type="button" class="button button-quiet" @click="emit('stop')">중지</button>
      <button type="submit" class="button" :disabled="!canAsk">질문</button>
    </div>
    <p class="small muted">답변은 틀릴 수 있습니다. 근거 조문을 함께 확인하세요.</p>
  </form>
</template>

<style scoped>
.form {
  position: sticky;
  bottom: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4) 0;
  background: var(--color-page);
  border-top: var(--border-width) solid var(--color-line);
}

.row {
  display: flex;
  gap: var(--space-2);
  align-items: flex-end;
}

.input {
  flex: 1;
  min-width: 0;
  max-height: 10rem;
  resize: none;
  field-sizing: content;
}
</style>
