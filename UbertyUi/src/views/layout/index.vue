<template>
  <div class="app-shell">
    <main class="content">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.app-shell {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  color: #243140;
  background: #f4f6f8;
}

.content {
  flex: 1;
  width: 100%;
  min-width: 0;
}
</style>
