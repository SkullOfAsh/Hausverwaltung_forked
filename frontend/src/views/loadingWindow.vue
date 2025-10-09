<script setup>
import ProgressSpinner from 'primevue/progressspinner';

defineProps({
  visible: { type: Boolean, default: false },
  message: { type: String, default: 'Loading, please wait...' }
});
</script>

<template>
  <div v-if="visible" class="fixed inset-0 bg-black bg-opacity-30 flex items-center justify-center z-50">
    <div class="bg-white dark:bg-gray-800 p-6 rounded shadow-lg flex flex-col items-center gap-4">
      <ProgressSpinner />
      <span class="font-medium">{{ message }}</span>
    </div>
  </div>
</template>
