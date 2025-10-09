<template>
  <div class="min-h-screen">
    <!-- Navbar -->
    <nav class="shadow p-4 flex justify-between items-center">
      <!-- Left Side Customers, Readings, Analyze Bar -->
      <div class="flex gap-4">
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
      </div>

      <!-- Right Side Darkmode button -->
      <div>
        <Button :icon="isDark ? 'pi pi-sun' : 'pi pi-moon'" @click="toggleDarkMode"
        v-tooltip="isDark ? 'Toggle light mode' : 'Toggle dark mode'" />
      </div>
    </nav>

    <!-- Main Content -->
    <main class="p-6">
      <RouterView />
    </main>
  </div>
</template>

<script setup>
import {ref, onMounted, provide } from 'vue'
import { RouterLink, RouterView } from 'vue-router'
import Button from 'primevue/button'

const isDark = ref(false)
provide('isDark', isDark)

// Dark Mode Toggle
function toggleDarkMode() {
  isDark.value = !isDark.value
  document.documentElement.classList.toggle('my-app-dark', isDark.value)
}

onMounted(() => {
  if (document.documentElement.classList.contains('my-app-dark')) {
    isDark.value = true
  }
})
</script>

<style>
/* Light Mode (Standard) */
body {
  background-color: #f9fafb;
  color: #111827;
  margin: 0;
  font-family: sans-serif;
}

nav {
  background-color: #ffffff;
  color: #111827;
}

a {
  color: #1d4ed8;
  text-decoration: none;
}

.p-button.p-button-secondary {
  border: 1px solid #374151 !important;
}

/* Dark Mode */
html.my-app-dark body {
  background-color: #1f2937;
  color: #f9fafb;
}

html.my-app-dark nav {
  background-color: #111827;
  color: #e5e7eb;
}

html.my-app-dark a {
  color: #60a5fa;
}

html.my-app-dark a.font-bold {
  color: #3b82f6;
}

/* Dark Mode Buttons */
html.my-app-dark .p-button.p-button-secondary {
  background-color: transparent;
  border: 1px solid #f9fafb;
  color: #f9fafb;
}

html.my-app-dark .p-button.p-button-secondary:hover {
  background-color: rgba(249, 250, 251, 0.1);
}
</style>

