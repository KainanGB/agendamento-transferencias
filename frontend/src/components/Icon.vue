<script setup lang="ts">
defineProps<{ name: 'arrow' | 'refresh' | 'alert' | 'check' }>()
</script>

<template>
  <svg
    class="icon"
    width="16"
    height="16"
    viewBox="0 0 16 16"
    fill="none"
    stroke="currentColor"
    stroke-width="1.6"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <path v-if="name === 'arrow'" d="M3 8h10M9 4l4 4-4 4" />
    <path v-else-if="name === 'refresh'" d="M13 8a5 5 0 1 1-1.5-3.6M13 2.5v2.4h-2.4" />
    <path v-else-if="name === 'alert'" d="M8 5v3.5M8 11h.01M8 1.8 14.5 13H1.5z" />
    <path v-else d="m3.5 8.5 3 3 6-7" />
  </svg>
</template>
