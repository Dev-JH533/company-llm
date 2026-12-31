<script setup lang="ts">
import type { Source } from '../types/chat'

defineProps<{ sources: Source[] }>()
</script>

<template>
  <ul class="list">
    <li v-for="(source, index) in sources" :key="source.id">
      <details class="source" :open="index === 0">
        <summary class="summary">
          <svg class="icon chevron" viewBox="0 0 16 16" aria-hidden="true">
            <path d="M6 3.5 10.5 8 6 12.5" fill="none" stroke="currentColor" stroke-width="1.5" />
          </svg>
          <span class="title">{{ source.documentTitle }} {{ source.articleNo }}({{ source.articleTitle }})</span>
        </summary>
        <div class="body">
          <p class="small muted date">시행일 {{ source.effectiveDate }}</p>
          <p class="plain-text">{{ source.content }}</p>
        </div>
      </details>
    </li>
  </ul>
</template>

<style scoped>
.list {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.source {
  background: var(--color-surface);
  border: var(--border-width) solid var(--color-line);
  border-radius: var(--radius-md);
}

.summary {
  display: flex;
  gap: var(--space-2);
  align-items: center;
  padding: var(--space-2) var(--space-4);
  cursor: pointer;
  list-style: none;
}

.summary::-webkit-details-marker {
  display: none;
}

.title {
  min-width: 0;
  font-weight: 600;
}

.source[open] .chevron {
  transform: rotate(90deg);
}

.body {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: 0 var(--space-4) var(--space-4);
}

.date {
  font-variant-numeric: tabular-nums;
}
</style>
