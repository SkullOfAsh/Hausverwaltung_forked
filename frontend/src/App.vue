<template>
  <div class="min-h-screen bg-gray-50 text-gray-900">
    <nav class="bg-white shadow p-4 flex gap-4">
      <RouterLink
          to="/customers"
          class="hover:text-blue-600"
          active-class="font-bold text-blue-600"
      >
        Customers
      </RouterLink>
      <RouterLink
          to="/readings"
          class="hover:text-blue-600"
          active-class="font-bold text-blue-600"
      >
        Readings
      </RouterLink>
      <RouterLink
          to="/readings-analyze"
          class="hover:text-blue-600"
          active-class="font-bold text-blue-600"
      >
        Analyze
      </RouterLink>
    </nav>
    <main class="p-6">
      <RouterView />
    </main>
  </div>
</template>

<script setup>
import { RouterLink, RouterView } from 'vue-router'
</script>
