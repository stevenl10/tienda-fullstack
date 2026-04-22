<script setup>
import { RouterLink, RouterView } from 'vue-router'
</script>

<template>
  <div class="flex gap-6">
    <!-- Sidebar -->
    <aside class="w-48 shrink-0">
      <nav class="bg-white rounded-xl border border-gray-200 p-3 sticky top-6">
        <p class="text-xs font-semibold text-gray-400 uppercase tracking-wider px-3 mb-2">
          Panel Admin
        </p>

        <RouterLink
          to="/admin/products"
          class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium transition-colors text-gray-600 hover:bg-indigo-50 hover:text-indigo-600"
          active-class="bg-indigo-50 text-indigo-600"
        >
          Productos
        </RouterLink>

        <RouterLink
          to="/admin/inventory"
          class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium transition-colors text-gray-600 hover:bg-indigo-50 hover:text-indigo-600"
          active-class="bg-indigo-50 text-indigo-600"
        >
          Inventario
        </RouterLink>
      </nav>
    </aside>

    <!-- Contenido -->
    <div class="flex-1">
      <RouterView />
    </div>
  </div>
</template>
