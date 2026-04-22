<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useProductsStore } from '@/stores/products'

const route = useRoute()
const router = useRouter()
const productsStore = useProductsStore()

const productId = route.params.id
const quantity = ref(1)
const result = ref(null)

// Genera un UUID v4 para la idempotencia
function generateUUID() {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0
    const v = c === 'x' ? r : (r & 0x3) | 0x8
    return v.toString(16)
  })
}

onMounted(async () => {
  await productsStore.fetchProduct(productId)
  await productsStore.fetchInventory(productId)
})

async function handlePurchase() {
  if (quantity.value < 1) {
    result.value = {
      success: false,
      isNetworkError: true,
      message: 'La cantidad debe ser mayor a 0',
    }
    return
  }

  if (quantity.value > productsStore.inventory?.available) {
    result.value = {
      success: false,
      message: `Stock insuficiente. Disponible: ${productsStore.inventory.available}`,
    }
    return
  }

  const idempotencyKey = generateUUID()

  const response = await productsStore.makePurchase(productId, quantity.value, idempotencyKey)

  result.value = response
}

function goBack() {
  router.push({ name: 'product-detail', params: { id: productId } })
}

function goToProducts() {
  router.push({ name: 'products' })
}
</script>

<template>
  <div class="max-w-lg mx-auto">
    <!-- Botón volver -->
    <button
      @click="goBack"
      class="flex items-center gap-2 text-gray-500 hover:text-indigo-600 mb-6 transition-colors text-sm font-medium"
    >
      ← Volver al producto
    </button>

    <!-- Loading -->
    <div v-if="productsStore.loading && !result" class="flex justify-center items-center py-20">
      <div
        class="animate-spin rounded-full h-10 w-10 border-4 border-indigo-600 border-t-transparent"
      ></div>
    </div>

    <div
      v-else-if="productsStore.currentProduct"
      class="bg-white rounded-2xl border border-gray-200 p-6 shadow-sm"
    >
      <h1 class="text-xl font-bold text-gray-800 mb-1">Confirmar compra</h1>
      <p class="text-gray-500 text-sm mb-6">Completa los detalles de tu compra</p>

      <!-- Info del producto -->
      <div class="bg-gray-50 rounded-xl p-4 mb-6">
        <div class="flex justify-between items-center">
          <div>
            <p class="font-semibold text-gray-800">
              {{ productsStore.currentProduct.name }}
            </p>
            <p class="text-sm text-gray-500">
              {{ productsStore.currentProduct.sku }}
            </p>
          </div>
          <p class="text-xl font-bold text-indigo-600">
            ${{ Number(productsStore.currentProduct.price).toFixed(2) }}
          </p>
        </div>
        <div class="mt-3 pt-3 border-t border-gray-200">
          <p class="text-sm text-gray-500">
            Stock disponible:
            <span class="font-semibold text-gray-700">
              {{ productsStore.inventory?.available ?? 0 }} unidades
            </span>
          </p>
        </div>
      </div>

      <!-- Resultado exitoso -->
      <div v-if="result?.success" class="bg-green-50 border border-green-200 rounded-xl p-5 mb-6">
        <p class="text-green-700 font-semibold text-lg mb-1">¡Compra exitosa!</p>
        <p class="text-green-600 text-sm">
          Compraste {{ quantity }} unidad(es) de
          {{ productsStore.currentProduct.name }}
        </p>
        <p class="text-green-500 text-xs mt-2">ID de compra: {{ result.purchase?.id }}</p>
        <div class="flex gap-3 mt-4">
          <button
            @click="goToProducts"
            class="flex-1 bg-green-600 hover:bg-green-700 text-white rounded-lg py-2 text-sm font-medium transition-colors"
          >
            Ver productos
          </button>
          <button
            @click="result = null"
            class="flex-1 border border-green-300 text-green-700 hover:bg-green-50 rounded-lg py-2 text-sm font-medium transition-colors"
          >
            Comprar más
          </button>
        </div>
      </div>

      <!-- Resultado fallido -->
      <div
        v-else-if="result && !result.success"
        class="bg-red-50 border border-red-200 rounded-xl p-4 mb-6"
      >
        <p class="text-red-700 font-medium">{{ result.message }}</p>
        <div class="flex gap-3 mt-3">
          <button @click="result = null" class="text-sm text-red-600 hover:underline">
            Intentar de nuevo
          </button>
          <button
            v-if="result.isNetworkError"
            @click="handlePurchase"
            class="text-sm bg-red-600 hover:bg-red-700 text-white px-3 py-1 rounded-lg transition-colors"
          >
            Reintentar automáticamente
          </button>
        </div>
      </div>

      <!-- Formulario de compra -->
      <div v-if="!result?.success">
        <div class="mb-5">
          <label class="block text-sm font-medium text-gray-700 mb-2"> Cantidad </label>
          <div class="flex items-center gap-3">
            <button
              @click="quantity > 1 && quantity--"
              class="w-10 h-10 rounded-lg border border-gray-300 flex items-center justify-center text-lg hover:bg-gray-50 transition-colors"
            >
              −
            </button>
            <input
              v-model.number="quantity"
              type="number"
              min="1"
              :max="productsStore.inventory?.available"
              class="w-20 text-center border border-gray-300 rounded-lg py-2 focus:outline-none focus:ring-2 focus:ring-indigo-500 font-semibold text-lg"
            />
            <button
              @click="quantity < (productsStore.inventory?.available ?? 0) && quantity++"
              class="w-10 h-10 rounded-lg border border-gray-300 flex items-center justify-center text-lg hover:bg-gray-50 transition-colors"
            >
              +
            </button>
          </div>
        </div>

        <!-- Total -->
        <div class="bg-indigo-50 rounded-xl p-4 mb-6">
          <div class="flex justify-between items-center">
            <span class="text-gray-600 font-medium">Total a pagar</span>
            <span class="text-2xl font-bold text-indigo-600">
              ${{ (Number(productsStore.currentProduct.price) * quantity).toFixed(2) }}
            </span>
          </div>
        </div>

        <!-- Botón comprar -->
        <button
          @click="handlePurchase"
          :disabled="productsStore.loading"
          class="w-full bg-indigo-600 hover:bg-indigo-700 disabled:bg-indigo-300 text-white font-semibold rounded-xl py-3 transition-colors"
        >
          {{
            productsStore.loading ? 'Procesando...' : `Confirmar compra de ${quantity} unidad(es)`
          }}
        </button>

        <p class="text-xs text-gray-400 text-center mt-3">
          Tu compra está protegida contra doble cobro
        </p>
      </div>
    </div>
  </div>
</template>
