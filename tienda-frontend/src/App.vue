<script setup>
import { ref } from 'vue'
import { RouterView, RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
const router = useRouter()
const showDropdown = ref(false)

function handleLogout() {
  authStore.logout()
  showDropdown.value = false
  router.push({ name: 'login' })
}

function getInitial() {
  return authStore.user ? authStore.user.charAt(0).toUpperCase() : 'U'
}
</script>

<template>
  <div class="min-h-screen bg-gray-50">
    <!-- Navbar -->
    <nav v-if="authStore.isAuthenticated" class="bg-white shadow-sm border-b border-gray-200">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div class="flex justify-between items-center h-16">
          <!-- Logo -->
          <RouterLink to="/" class="text-xl font-bold text-indigo-600 hover:text-indigo-700">
            Tienda
          </RouterLink>

          <!-- Links -->
          <div class="flex items-center gap-6">
            <!-- Avatar con dropdown -->
            <div class="relative">
              <button
                @click="showDropdown = !showDropdown"
                class="flex items-center gap-2 focus:outline-none"
              >
                <!-- Avatar círculo -->
                <div
                  class="w-8 h-8 rounded-full bg-indigo-600 flex items-center justify-center text-white text-sm font-bold hover:bg-indigo-700 transition-colors"
                >
                  {{ getInitial() }}
                </div>
              </button>

              <!-- Dropdown -->
              <div
                v-if="showDropdown"
                class="absolute right-0 mt-2 w-48 bg-white rounded-xl shadow-lg border border-gray-200 py-1 z-50"
              >
                <!-- Info usuario -->
                <div class="px-4 py-3 border-b border-gray-100">
                  <div class="flex items-center gap-3">
                    <div
                      class="w-9 h-9 rounded-full bg-indigo-600 flex items-center justify-center text-white text-sm font-bold"
                    >
                      {{ getInitial() }}
                    </div>
                    <div>
                      <p class="text-sm font-semibold text-gray-800">
                        {{ authStore.user }}
                      </p>
                      <p class="text-xs text-indigo-600 font-medium">Administrador</p>
                    </div>
                  </div>
                </div>

                <!-- Opciones -->
                <div class="py-1">
                  <RouterLink
                    to="/"
                    @click="showDropdown = false"
                    class="flex items-center gap-2 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50 transition-colors"
                  >
                    Productos
                  </RouterLink>
                  <RouterLink
                    to="/admin/products"
                    @click="showDropdown = false"
                    class="flex items-center gap-2 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50 transition-colors"
                  >
                    Panel admin
                  </RouterLink>
                </div>

                <div class="border-t border-gray-100 py-1">
                  <button
                    @click="handleLogout"
                    class="w-full flex items-center gap-2 px-4 py-2 text-sm text-red-500 hover:bg-red-50 transition-colors"
                  >
                    Cerrar sesión
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </nav>

    <!-- Cerrar dropdown al hacer clic afuera -->
    <div v-if="showDropdown" @click="showDropdown = false" class="fixed inset-0 z-40"></div>

    <!-- Contenido -->
    <main class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <RouterView />
    </main>
  </div>
</template>
