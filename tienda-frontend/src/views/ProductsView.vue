<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useProductsStore } from '@/stores/products'

const router = useRouter()
const productsStore = useProductsStore()

const search = ref('')
const status = ref('')
const sortBy = ref('createdAt')
const sortDir = ref('desc')
const page = ref(0)

async function loadProducts() {
  const params = {
    page: page.value,
    size: 10,
    sortBy: sortBy.value,
    sortDir: sortDir.value,
  }
  if (search.value) params.search = search.value
  if (status.value) params.status = status.value

  await productsStore.fetchProducts(params)
}

function handleSearch() {
  page.value = 0
  loadProducts()
}

function goToDetail(productId) {
  router.push({ name: 'product-detail', params: { id: productId } })
}

function prevPage() {
  if (page.value > 0) {
    page.value--
    loadProducts()
  }
}

function nextPage() {
  if (page.value < productsStore.pagination.totalPages - 1) {
    page.value++
    loadProducts()
  }
}

watch([sortBy, sortDir, status], () => {
  page.value = 0
  loadProducts()
})

onMounted(() => loadProducts())
</script>

<template>
  <div>
    <!-- Header -->
    <div class="flex justify-between items-center mb-6">
      <h1 class="text-2xl font-bold text-gray-800">Productos</h1>
      <span class="text-sm text-gray-500">
        {{ productsStore.pagination.total }} productos en total
      </span>
    </div>

    <!-- Filtros -->
    <div class="bg-white rounded-xl shadow-sm border border-gray-200 p-4 mb-6">
      <div class="flex flex-wrap gap-3">
        <!-- Búsqueda -->
        <div class="flex-1 min-w-48">
          <input
            v-model="search"
            @keyup.enter="handleSearch"
            type="text"
            placeholder="Buscar por SKU o nombre..."
            class="w-full border border-gray-300 rounded-lg px-4 py-2 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent text-sm"
          />
        </div>

        <!-- Filtro status -->
        <select
          v-model="status"
          class="border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
        >
          <option value="">Todos</option>
          <option value="ACTIVE">Activos</option>
          <option value="INACTIVE">Inactivos</option>
        </select>

        <!-- Ordenar por -->
        <select
          v-model="sortBy"
          class="border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
        >
          <option value="createdAt">Fecha</option>
          <option value="price">Precio</option>
        </select>

        <!-- Dirección -->
        <select
          v-model="sortDir"
          class="border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
        >
          <option value="desc">Mayor a menor</option>
          <option value="asc">Menor a mayor</option>
        </select>

        <!-- Botón buscar -->
        <button
          @click="handleSearch"
          class="bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg px-4 py-2 text-sm font-medium transition-colors"
        >
          Buscar
        </button>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="productsStore.loading" class="flex justify-center items-center py-20">
      <div
        class="animate-spin rounded-full h-10 w-10 border-4 border-indigo-600 border-t-transparent"
      ></div>
    </div>

    <!-- Error -->
    <div
      v-else-if="productsStore.error"
      class="bg-red-50 border border-red-200 rounded-xl p-6 text-center"
    >
      <p class="text-red-600 font-medium">{{ productsStore.error }}</p>
      <button @click="loadProducts" class="mt-3 text-sm text-indigo-600 hover:underline">
        Reintentar
      </button>
    </div>

    <!-- Empty -->
    <div
      v-else-if="productsStore.products.length === 0"
      class="bg-white rounded-xl border border-gray-200 p-12 text-center"
    >
      <p class="text-gray-500 text-lg">No se encontraron productos</p>
      <p class="text-gray-400 text-sm mt-1">Intenta con otros filtros de búsqueda</p>
    </div>

    <!-- Lista de productos -->
    <div v-else class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
      <div
        v-for="product in productsStore.products"
        :key="product.id"
        @click="goToDetail(product.id)"
        class="bg-white rounded-xl border border-gray-200 p-5 hover:shadow-md hover:border-indigo-300 cursor-pointer transition-all duration-200"
      >
        <!-- Badge status -->
        <div class="flex justify-between items-start mb-3">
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
          <span class="text-xs text-gray-400">{{ product.sku }}</span>
        </div>

        <h3 class="font-semibold text-gray-800 mb-1">{{ product.name }}</h3>

        <p class="text-2xl font-bold text-indigo-600">${{ Number(product.price).toFixed(2) }}</p>
      </div>
    </div>

    <!-- Paginación -->
    <div
      v-if="productsStore.pagination.totalPages > 1"
      class="flex justify-center items-center gap-4 mt-8"
    >
      <button
        @click="prevPage"
        :disabled="page === 0"
        class="px-4 py-2 rounded-lg border border-gray-300 text-sm disabled:opacity-40 hover:bg-gray-50 transition-colors"
      >
        Anterior
      </button>
      <span class="text-sm text-gray-600">
        Página {{ page + 1 }} de {{ productsStore.pagination.totalPages }}
      </span>
      <button
        @click="nextPage"
        :disabled="page >= productsStore.pagination.totalPages - 1"
        class="px-4 py-2 rounded-lg border border-gray-300 text-sm disabled:opacity-40 hover:bg-gray-50 transition-colors"
      >
        Siguiente
      </button>
    </div>
  </div>
</template>
