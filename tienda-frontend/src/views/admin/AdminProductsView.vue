<script setup>
import { ref, onMounted } from 'vue'
import api from '@/services/api'

const products = ref([])
const loading = ref(false)
const error = ref(null)

// Modal
const showModal = ref(false)
const editingId = ref(null)
const modalLoading = ref(false)
const modalError = ref(null)
const successMsg = ref(null)

const form = ref({
  sku: '',
  name: '',
  price: '',
  status: 'ACTIVE',
})

async function loadProducts() {
  loading.value = true
  error.value = null
  try {
    const res = await api.get('/api/v1/products?size=100')
    products.value = res.data.data.map((item) => ({
      id: item.id,
      ...item.attributes,
    }))
  } catch {
    error.value = 'Error al cargar productos'
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  modalError.value = null
  form.value = { sku: '', name: '', price: '', status: 'ACTIVE' }
  showModal.value = true
}

function openEdit(product) {
  editingId.value = product.id
  modalError.value = null
  form.value = {
    sku: product.sku,
    name: product.name,
    price: product.price,
    status: product.status,
  }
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
    if (editingId.value) {
      await api.patch(`/api/v1/products/${editingId.value}`, {
        name: form.value.name,
        price: Number(form.value.price),
        status: form.value.status,
      })
      successMsg.value = 'Producto actualizado correctamente'
    } else {
      await api.post('/api/v1/products', {
        sku: form.value.sku,
        name: form.value.name,
        price: Number(form.value.price),
      })
      successMsg.value = 'Producto creado correctamente'
    }

    closeModal()
    await loadProducts()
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

async function handleDelete(product) {
  if (!confirm(`¿Eliminar "${product.name}"?`)) return

  try {
    await api.delete(`/api/v1/products/${product.id}`)
    successMsg.value = 'Producto eliminado correctamente'
    await loadProducts()
    setTimeout(() => (successMsg.value = null), 3000)
  } catch {
    error.value = 'Error al eliminar el producto'
  }
}

onMounted(() => loadProducts())
</script>

<template>
  <div>
    <!-- Header -->
    <div class="flex justify-between items-center mb-6">
      <h1 class="text-2xl font-bold text-gray-800">Gestión de Productos</h1>
      <button
        @click="openCreate"
        class="bg-indigo-600 hover:bg-indigo-700 text-white font-medium rounded-lg px-4 py-2 text-sm transition-colors"
      >
        + Nuevo producto
      </button>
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
            <th class="text-left px-4 py-3 font-medium text-gray-600">Nombre</th>
            <th class="text-left px-4 py-3 font-medium text-gray-600">Precio</th>
            <th class="text-left px-4 py-3 font-medium text-gray-600">Estado</th>
            <th class="text-left px-4 py-3 font-medium text-gray-600">Acciones</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-gray-100">
          <tr
            v-for="product in products"
            :key="product.id"
            class="hover:bg-gray-50 transition-colors"
          >
            <td class="px-4 py-3 font-mono text-gray-600">{{ product.sku }}</td>
            <td class="px-4 py-3 font-medium text-gray-800">{{ product.name }}</td>
            <td class="px-4 py-3 text-indigo-600 font-semibold">
              ${{ Number(product.price).toFixed(2) }}
            </td>
            <td class="px-4 py-3">
              <span
                class="text-xs font-medium px-2 py-1 rounded-full"
                :class="
                  product.status === 'ACTIVE'
                    ? 'bg-green-100 text-green-700'
                    : 'bg-gray-100 text-gray-500'
                "
              >
                {{ product.status === 'ACTIVE' ? 'Activo' : 'Inactivo' }}
              </span>
            </td>
            <td class="px-4 py-3">
              <div class="flex gap-2">
                <button
                  @click="openEdit(product)"
                  class="text-xs text-indigo-600 hover:text-indigo-800 font-medium transition-colors"
                >
                  Editar
                </button>
                <button
                  @click="handleDelete(product)"
                  class="text-xs text-red-500 hover:text-red-700 font-medium transition-colors"
                >
                  Eliminar
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <div v-if="products.length === 0 && !loading" class="text-center py-12 text-gray-400">
        No hay productos registrados
      </div>
    </div>

    <!-- Modal crear/editar -->
    <div
      v-if="showModal"
      class="fixed inset-0 bg-black bg-opacity-40 flex items-center justify-center z-50"
    >
      <div class="bg-white rounded-2xl shadow-xl p-6 w-full max-w-md mx-4">
        <h2 class="text-lg font-bold text-gray-800 mb-4">
          {{ editingId ? 'Editar producto' : 'Nuevo producto' }}
        </h2>

        <!-- Error modal -->
        <div
          v-if="modalError"
          class="bg-red-50 border border-red-200 text-red-700 rounded-lg px-3 py-2 mb-4 text-sm"
        >
          {{ modalError }}
        </div>

        <form @submit.prevent="handleSubmit" class="space-y-4">
          <!-- SKU solo en creación -->
          <div v-if="!editingId">
            <label class="block text-sm font-medium text-gray-700 mb-1"> SKU </label>
            <input
              v-model="form.sku"
              type="text"
              placeholder="CAM-001"
              required
              class="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>

          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1"> Nombre </label>
            <input
              v-model="form.name"
              type="text"
              placeholder="Camisa Azul"
              required
              class="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>

          <div>
            <label class="block text-sm font-medium text-gray-700 mb-1"> Precio </label>
            <input
              v-model="form.price"
              type="number"
              step="0.01"
              min="0"
              placeholder="29.99"
              required
              class="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>

          <!-- Status solo en edición -->
          <div v-if="editingId">
            <label class="block text-sm font-medium text-gray-700 mb-1"> Estado </label>
            <select
              v-model="form.status"
              class="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            >
              <option value="ACTIVE">Activo</option>
              <option value="INACTIVE">Inactivo</option>
            </select>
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
