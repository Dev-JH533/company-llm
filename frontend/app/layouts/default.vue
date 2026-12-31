<template>
  <div class="frame">
    <header class="header">
      <div class="inner bar">
        <NuxtLink to="/" class="name">사내 규정 안내</NuxtLink>
      </div>
    </header>
    <main class="inner main">
      <slot />
    </main>
  </div>
</template>

<style scoped>
.frame {
  display: flex;
  flex-direction: column;
  min-height: 100dvh;
}

.header {
  background: var(--color-surface);
  border-bottom: var(--border-width) solid var(--color-line);
}

.inner {
  width: 100%;
  max-width: var(--page-width);
  margin: 0 auto;
  padding: 0 var(--space-6);
}

.bar {
  display: flex;
  align-items: center;
  min-height: var(--header-height);
}

.name {
  color: var(--color-text);
  font-weight: 700;
  text-decoration: none;
}

.main {
  display: flex;
  flex: 1;
  flex-direction: column;
}

@media (width < 768px) {
  .inner {
    padding: 0 var(--space-4);
  }
}
</style>
