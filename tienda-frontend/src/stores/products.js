import { defineStore } from 'pinia'
import { ref } from 'vue'
import api, { inventoryApi } from '@/services/api'

export const useProductsStore = defineStore('products', () => {
  // ── Estado ────────────────────────────────────────────────────────────────
  const products = ref([])
  const currentProduct = ref(null)
  const inventory = ref(null)
  const loading = ref(false)
  const error = ref(null)
  const pagination = ref({
    total: 0,
    page: 0,
    pageSize: 10,
    totalPages: 0,
  })

  // Cache simple con expiración de 5 minutos
  const cache = ref({})
  const CACHE_TTL = 5 * 60 * 1000

  // ── Helpers ───────────────────────────────────────────────────────────────
  function getCacheKey(params) {
    return JSON.stringify(params)
  }

  function isCacheValid(key) {
    if (!cache.value[key]) return false
    return Date.now() - cache.value[key].timestamp < CACHE_TTL
  }

  // ── Actions ───────────────────────────────────────────────────────────────
  async function fetchProducts(params = {}) {
    const cacheKey = getCacheKey(params)

    // Si hay cache válido, usarlo
    if (isCacheValid(cacheKey)) {
      products.value = cache.value[cacheKey].data
      pagination.value = cache.value[cacheKey].pagination
      return
    }

    loading.value = true
    error.value = null

    try {
      const response = await api.get('/api/v1/products', { params })
      const data = response.data

      products.value = data.data.map((item) => item.attributes)
      pagination.value = data.meta

      // Guardar en cache
      cache.value[cacheKey] = {
        data: products.value,
        pagination: pagination.value,
        timestamp: Date.now(),
      }
    } catch (err) {
      error.value = getErrorMessage(err)
    } finally {
      loading.value = false
    }
  }

  async function fetchProduct(id) {
    loading.value = true
    error.value = null

    try {
      const response = await api.get(`/api/v1/products/${id}`)
      currentProduct.value = response.data.data.attributes
      currentProduct.value.id = id
    } catch (err) {
      if (err.response?.status === 404) {
        error.value = 'Producto no encontrado'
      } else {
        error.value = getErrorMessage(err)
      }
    } finally {
      loading.value = false
    }
  }

  async function fetchInventory(productId) {
    try {
      const response = await inventoryApi.get(`/api/v1/inventory/${productId}`)
      inventory.value = response.data.data.attributes
    } catch (err) {
      if (err.response?.status === 404) {
        inventory.value = { available: 0 }
      } else {
        inventory.value = null
      }
    }
  }

  async function makePurchase(productId, quantity, idempotencyKey) {
    loading.value = true
    error.value = null

    try {
      const response = await inventoryApi.post(
        '/api/v1/purchases',
        { productId, quantity },
        { headers: { 'Idempotency-Key': idempotencyKey } },
      )

      // Invalidar cache para reflejar el nuevo stock
      cache.value = {}

      // Actualizar inventario local
      if (inventory.value) {
        inventory.value.available -= quantity
      }

      return {
        success: true,
        purchase: response.data.data.attributes,
      }
    } catch (err) {
      if (err.response?.status === 409) {
        return {
          success: false,
          message: err.response.data.errors[0].detail,
        }
      }
      if (err.code === 'ECONNABORTED') {
        return {
          success: false,
          message: 'El servidor tardó demasiado en responder. Intenta de nuevo.',
        }
      }
      return {
        success: false,
        message: getErrorMessage(err),
      }
    } finally {
      loading.value = false
    }
  }

  function clearError() {
    error.value = null
  }

  function getErrorMessage(err) {
    if (err.code === 'ECONNABORTED') {
      return 'Tiempo de espera agotado. Verifica tu conexión.'
    }
    if (err.response?.data?.errors?.[0]?.detail) {
      return err.response.data.errors[0].detail
    }
    return 'Ocurrió un error inesperado. Intenta de nuevo.'
  }

  return {
    products,
    currentProduct,
    inventory,
    loading,
    error,
    pagination,
    fetchProducts,
    fetchProduct,
    fetchInventory,
    makePurchase,
    clearError,
  }
})
