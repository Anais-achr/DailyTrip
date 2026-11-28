<template>
  <div :class="containerClass">
    <div class="spinner-grow spinner-grow-sm text-primary" role="status">
    </div>
    <div class="spinner-grow spinner-grow-sm text-primary" role="status">
    </div>
    <div class="spinner-grow spinner-grow-sm text-primary" role="status">
    </div>
    <p v-if="text" class="text-muted mt-2">{{ text }}</p>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  text?: string
  containerClass?: string
}>()
</script>

<style scoped>
</style>

