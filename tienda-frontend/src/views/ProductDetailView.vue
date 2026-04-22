<script setup>
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useProductsStore } from '@/stores/products'

const route = useRoute()
const router = useRouter()
const productsStore = useProductsStore()

const productId = route.params.id

onMounted(async () => {
  await productsStore.fetchProduct(productId)
  await productsStore.fetchInventory(productId)
})

function goToPurchase() {
  router.push({ name: 'purchase', params: { id: productId } })
}

function goBack() {
  router.push({ name: 'products' })
}
</script>

<template>
  <div>
    <!-- Botón volver -->
    <button
      @click="goBack"
      class="flex items-center gap-2 text-gray-500 hover:text-indigo-600 mb-6 transition-colors text-sm font-medium"
    >
      ← Volver a productos
    </button>

    <!-- Loading -->
    <div v-if="productsStore.loading" class="flex justify-center items-center py-20">
      <div
        class="animate-spin rounded-full h-10 w-10 border-4 border-indigo-600 border-t-transparent"
      ></div>
    </div>

    <!-- Error -->
    <div
      v-else-if="productsStore.error"
      class="bg-red-50 border border-red-200 rounded-xl p-8 text-center"
    >
      <p class="text-red-600 font-medium text-lg">{{ productsStore.error }}</p>
      <button @click="goBack" class="mt-4 text-sm text-indigo-600 hover:underline">
        Volver a productos
      </button>
    </div>

    <!-- Detalle del producto -->
    <div v-else-if="productsStore.currentProduct">
      <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
        <!-- Info del producto -->
        <div class="bg-white rounded-2xl border border-gray-200 p-6 shadow-sm">
          <div class="flex justify-between items-start mb-4">
            <span
              class="text-xs font-medium px-2 py-1 rounded-full"
              :class="
                productsStore.currentProduct.status === 'ACTIVE'
                  ? 'bg-green-100 text-green-700'
                  : 'bg-gray-100 text-gray-500'
              "
            >
              {{ productsStore.currentProduct.status === 'ACTIVE' ? 'Activo' : 'Inactivo' }}
            </span>
            <span class="text-sm text-gray-400 font-mono">
              {{ productsStore.currentProduct.sku }}
            </span>
          </div>

          <h1 class="text-2xl font-bold text-gray-800 mb-2">
            {{ productsStore.currentProduct.name }}
          </h1>

          <p class="text-4xl font-bold text-indigo-600 mb-6">
            ${{ Number(productsStore.currentProduct.price).toFixed(2) }}
          </p>

          <div class="border-t border-gray-100 pt-4 space-y-2">
            <div class="flex justify-between text-sm">
              <span class="text-gray-500">ID</span>
              <span class="text-gray-700 font-mono text-xs">
                {{ productsStore.currentProduct.id }}
              </span>
            </div>
            <div class="flex justify-between text-sm">
              <span class="text-gray-500">Creado</span>
              <span class="text-gray-700">
                {{
                  productsStore.currentProduct.createdAt
                    ? new Date(productsStore.currentProduct.createdAt).toLocaleDateString('es-CO')
                    : 'N/A'
                }}
              </span>
            </div>
          </div>
        </div>

        <!-- Inventario y compra -->
        <div class="bg-white rounded-2xl border border-gray-200 p-6 shadow-sm">
          <h2 class="text-lg font-semibold text-gray-800 mb-4">Inventario disponible</h2>

          <!-- Stock disponible -->
          <div v-if="productsStore.inventory !== null">
            <div class="flex items-center gap-3 mb-6">
              <span
                class="text-5xl font-bold"
                :class="productsStore.inventory.available > 0 ? 'text-green-600' : 'text-red-500'"
              >
                {{ productsStore.inventory.available }}
              </span>
              <span class="text-gray-500">unidades disponibles</span>
            </div>

            <!-- Barra de stock -->
            <div class="w-full bg-gray-100 rounded-full h-2 mb-6">
              <div
                class="h-2 rounded-full transition-all"
                :class="
                  productsStore.inventory.available > 20
                    ? 'bg-green-500'
                    : productsStore.inventory.available > 5
                      ? 'bg-yellow-500'
                      : 'bg-red-500'
                "
                :style="`width: ${Math.min(productsStore.inventory.available, 100)}%`"
              ></div>
            </div>

            <!-- Botón comprar -->
            <button
              v-if="
                productsStore.currentProduct.status === 'ACTIVE' &&
                productsStore.inventory.available > 0
              "
              @click="goToPurchase"
              class="w-full bg-indigo-600 hover:bg-indigo-700 text-white font-semibold rounded-xl py-3 transition-colors"
            >
              Comprar ahora
            </button>

            <!-- Sin stock -->
            <div
              v-else-if="productsStore.inventory.available === 0"
              class="bg-red-50 border border-red-200 rounded-xl p-4 text-center"
            >
              <p class="text-red-600 font-medium">Sin stock disponible</p>
            </div>

            <!-- Producto inactivo -->
            <div v-else class="bg-gray-50 border border-gray-200 rounded-xl p-4 text-center">
              <p class="text-gray-500">Producto no disponible</p>
            </div>
          </div>

          <!-- Sin inventario registrado -->
          <div v-else class="bg-yellow-50 border border-yellow-200 rounded-xl p-4 text-center">
            <p class="text-yellow-700">No hay información de inventario para este producto</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
