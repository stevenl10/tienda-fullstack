<script setup>
import { ref, onMounted } from 'vue'
import api from '@/services/api'
import { inventoryApi } from '@/services/api'

const products = ref([])
const inventory = ref([])
const loading = ref(false)
const error = ref(null)
const successMsg = ref(null)

// Modal inventario
const showModal = ref(false)
const modalMode = ref('create')
const modalLoading = ref(false)
const modalError = ref(null)
const selectedProduct = ref(null)

const form = ref({
  productId: '',
  available: 0,
})

async function loadData() {
  loading.value = true
  error.value = null
  try {
    const res = await api.get('/api/v1/products?size=100')
    products.value = res.data.data.map((item) => ({
      id: item.id,
      ...item.attributes,
    }))

    // Cargar inventario de cada producto
    const inventoryData = []
    for (const product of products.value) {
      try {
        const invRes = await inventoryApi.get(`/api/v1/inventory/${product.id}`)
        inventoryData.push({
          productId: product.id,
          productName: product.name,
          productSku: product.sku,
          ...invRes.data.data.attributes,
        })
      } catch {
        inventoryData.push({
          productId: product.id,
          productName: product.name,
          productSku: product.sku,
          available: null,
        })
      }
    }
    inventory.value = inventoryData
  } catch {
    error.value = 'Error al cargar los datos'
  } finally {
    loading.value = false
  }
}

function openCreate(product) {
  modalMode.value = 'create'
  modalError.value = null
  selectedProduct.value = product
  form.value = { productId: product.id, available: 0 }
  showModal.value = true
}

function openEdit(item) {
  modalMode.value = 'edit'
  modalError.value = null
  selectedProduct.value = { id: item.productId, name: item.productName }
  form.value = { productId: item.productId, available: item.available }
  showModal.value = true
}

function closeModal() {
  showModal.value = false
  modalError.value = null
}

async function handleSubmit() {
  modalLoading.value = true
  modalError.value = null

  try {
    if (modalMode.value === 'create') {
      await inventoryApi.post('/api/v1/inventory', {
        productId: form.value.productId,
        available: Number(form.value.available),
      })
      successMsg.value = 'Inventario creado correctamente'
    } else {
      await inventoryApi.patch(`/api/v1/inventory/${form.value.productId}`, {
        available: Number(form.value.available),
      })
      successMsg.value = 'Stock actualizado correctamente'
    }

    closeModal()
    await loadData()
    setTimeout(() => (successMsg.value = null), 3000)
  } catch (err) {
    if (err.response?.data?.errors?.[0]?.detail) {
      modalError.value = err.response.data.errors[0].detail
    } else {
      modalError.value = 'Ocurrió un error. Intenta de nuevo.'
    }
  } finally {
    modalLoading.value = false
  }
}

onMounted(() => loadData())
</script>

<template>
  <div>
    <!-- Header -->
    <div class="flex justify-between items-center mb-6">
      <h1 class="text-2xl font-bold text-gray-800">Gestión de Inventario</h1>
    </div>

    <!-- Éxito -->
    <div
      v-if="successMsg"
      class="bg-green-50 border border-green-200 text-green-700 rounded-lg px-4 py-3 mb-4 text-sm"
    >
      {{ successMsg }}
    </div>

    <!-- Error -->
    <div
      v-if="error"
      class="bg-red-50 border border-red-200 text-red-700 rounded-lg px-4 py-3 mb-4 text-sm"
    >
      {{ error }}
    </div>

    <!-- Loading -->
    <div v-if="loading" class="flex justify-center py-12">
      <div
        class="animate-spin rounded-full h-8 w-8 border-4 border-indigo-600 border-t-transparent"
      ></div>
    </div>

    <!-- Tabla -->
    <div v-else class="bg-white rounded-xl border border-gray-200 overflow-hidden">
      <table class="w-full text-sm">
        <thead class="bg-gray-50 border-b border-gray-200">
          <tr>
            <th class="text-left px-4 py-3 font-medium text-gray-600">SKU</th>
            <th class="text-left px-4 py-3 font-medium text-gray-600">Producto</th>
            <th class="text-left px-4 py-3 font-medium text-gray-600">Stock disponible</th>
            <th class="text-left px-4 py-3 font-medium text-gray-600">Estado</th>
            <th class="text-left px-4 py-3 font-medium text-gray-600">Acciones</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-gray-100">
          <tr
            v-for="item in inventory"
            :key="item.productId"
            class="hover:bg-gray-50 transition-colors"
          >
            <td class="px-4 py-3 font-mono text-gray-600">
              {{ item.productSku }}
            </td>

            <td class="px-4 py-3 font-medium text-gray-800">
              {{ item.productName }}
            </td>

            <td class="px-4 py-3">
              <span
                v-if="item.available !== null"
                class="font-bold text-lg"
                :class="
                  item.available > 20
                    ? 'text-green-600'
                    : item.available > 5
                      ? 'text-yellow-500'
                      : 'text-red-500'
                "
              >
                {{ item.available }}
              </span>
              <span v-else class="text-gray-400 text-xs"> Sin inventario </span>
            </td>

            <td class="px-4 py-3">
              <span
                v-if="item.available !== null"
                class="text-xs font-medium px-2 py-1 rounded-full"
                :class="
                  item.available > 0 ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-600'
                "
              >
                {{ item.available > 0 ? 'En stock' : 'Agotado' }}
              </span>
              <span
                v-else
                class="text-xs font-medium px-2 py-1 rounded-full bg-yellow-100 text-yellow-700"
              >
                No registrado
              </span>
            </td>

            <td class="px-4 py-3">
              <button
                v-if="item.available === null"
                @click="openCreate(products.find((p) => p.id === item.productId))"
                class="text-xs text-indigo-600 hover:text-indigo-800 font-medium transition-colors"
              >
                Crear inventario
              </button>
              <button
                v-else
                @click="openEdit(item)"
                class="text-xs text-indigo-600 hover:text-indigo-800 font-medium transition-colors"
              >
                Actualizar stock
              </button>
            </td>
          </tr>
        </tbody>
      </table>

      <div v-if="inventory.length === 0 && !loading" class="text-center py-12 text-gray-400">
        No hay productos registrados
      </div>
    </div>

    <!-- Modal -->
    <div
      v-if="showModal"
      class="fixed inset-0 bg-black bg-opacity-40 flex items-center justify-center z-50"
    >
      <div class="bg-white rounded-2xl shadow-xl p-6 w-full max-w-md mx-4">
        <h2 class="text-lg font-bold text-gray-800 mb-1">
          {{ modalMode === 'create' ? 'Crear inventario' : 'Actualizar stock' }}
        </h2>
        <p class="text-sm text-gray-500 mb-4">
          {{ selectedProduct?.name }}
        </p>

        <!-- Error modal -->
        <div
          v-if="modalError"
          class="bg-red-50 border border-red-200 text-red-700 rounded-lg px-3 py-2 mb-4 text-sm"
        >
          {{ modalError }}
        </div>

        <form @submit.prevent="handleSubmit" class="space-y-4">
          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1">
              {{ modalMode === 'create' ? 'Stock inicial' : 'Nuevo stock disponible' }}
            </label>
            <input
              v-model="form.available"
              type="number"
              min="0"
              required
              class="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>

          <div class="flex gap-3 pt-2">
            <button
              type="button"
              @click="closeModal"
              class="flex-1 border border-gray-300 text-gray-700 rounded-lg py-2 text-sm font-medium hover:bg-gray-50 transition-colors"
            >
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="modalLoading"
              class="flex-1 bg-indigo-600 hover:bg-indigo-700 disabled:bg-indigo-300 text-white rounded-lg py-2 text-sm font-medium transition-colors"
            >
              {{ modalLoading ? 'Guardando...' : 'Guardar' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>
