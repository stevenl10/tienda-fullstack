import { setActivePinia, createPinia } from 'pinia'
import { describe, it, expect, beforeEach, vi } from 'vitest'
import { useProductsStore } from '@/stores/products'
import api, { inventoryApi } from '@/services/api'

vi.mock('@/services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    patch: vi.fn(),
    delete: vi.fn(),
  },
  inventoryApi: {
    get: vi.fn(),
    post: vi.fn(),
    patch: vi.fn(),
  },
}))

describe('Products Store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  // ── Estado inicial ────────────────────────────────────────────────────────

  it('inicia con estado vacío', () => {
    const store = useProductsStore()
    expect(store.products).toEqual([])
    expect(store.currentProduct).toBeNull()
    expect(store.inventory).toBeNull()
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()
  })

  // ── fetchProducts ─────────────────────────────────────────────────────────

  it('fetchProducts carga productos correctamente', async () => {
    api.get.mockResolvedValue({
      data: {
        data: [
          {
            id: '123',
            attributes: {
              id: '123',
              sku: 'CAM-001',
              name: 'Camisa Azul',
              price: 29.99,
              status: 'ACTIVE',
            },
          },
        ],
        meta: { total: 1, page: 0, pageSize: 10, totalPages: 1 },
      },
    })

    const store = useProductsStore()
    await store.fetchProducts({ page: 0, size: 10 })

    expect(store.products).toHaveLength(1)
    expect(store.products[0].sku).toBe('CAM-001')
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()
    expect(store.pagination.total).toBe(1)
  })

  it('fetchProducts maneja error correctamente', async () => {
    api.get.mockRejectedValue(new Error('Network error'))

    const store = useProductsStore()
    await store.fetchProducts()

    expect(store.products).toEqual([])
    expect(store.loading).toBe(false)
    expect(store.error).toBe('Ocurrió un error inesperado. Intenta de nuevo.')
  })

  it('fetchProducts usa cache cuando es válido', async () => {
    api.get.mockResolvedValue({
      data: {
        data: [{ id: '123', attributes: { sku: 'CAM-001' } }],
        meta: { total: 1, page: 0, pageSize: 10, totalPages: 1 },
      },
    })

    const store = useProductsStore()
    await store.fetchProducts({ page: 0 })
    await store.fetchProducts({ page: 0 })

    expect(api.get).toHaveBeenCalledTimes(1)
  })

  // ── fetchProduct ──────────────────────────────────────────────────────────

  it('fetchProduct carga producto por id', async () => {
    api.get.mockResolvedValue({
      data: {
        data: {
          id: '123',
          attributes: {
            sku: 'CAM-001',
            name: 'Camisa Azul',
            price: 29.99,
            status: 'ACTIVE',
          },
        },
      },
    })

    const store = useProductsStore()
    await store.fetchProduct('123')

    expect(store.currentProduct).not.toBeNull()
    expect(store.currentProduct.sku).toBe('CAM-001')
    expect(store.error).toBeNull()
  })

  it('fetchProduct maneja 404', async () => {
    api.get.mockRejectedValue({
      response: { status: 404 },
    })

    const store = useProductsStore()
    await store.fetchProduct('uuid-invalido')

    expect(store.currentProduct).toBeNull()
    expect(store.error).toBe('Producto no encontrado')
  })

  // ── fetchInventory ────────────────────────────────────────────────────────

  it('fetchInventory carga inventario correctamente', async () => {
    inventoryApi.get.mockResolvedValue({
      data: {
        data: {
          attributes: {
            available: 100,
            reserved: 0,
          },
        },
      },
    })

    const store = useProductsStore()
    await store.fetchInventory('product-123')

    expect(store.inventory).not.toBeNull()
    expect(store.inventory.available).toBe(100)
  })

  it('fetchInventory maneja 404 con available 0', async () => {
    inventoryApi.get.mockRejectedValue({
      response: { status: 404 },
    })

    const store = useProductsStore()
    await store.fetchInventory('product-sin-inventario')

    expect(store.inventory).toEqual({ available: 0 })
  })

  // ── makePurchase ──────────────────────────────────────────────────────────

  it('makePurchase exitosa descuenta inventario', async () => {
    inventoryApi.post.mockResolvedValue({
      data: {
        data: {
          attributes: {
            id: 'purchase-123',
            productId: 'product-123',
            quantity: 5,
            status: 'COMPLETED',
          },
        },
      },
    })

    const store = useProductsStore()
    store.inventory = { available: 100 }

    const result = await store.makePurchase('product-123', 5, 'idempotency-key')

    expect(result.success).toBe(true)
    expect(store.inventory.available).toBe(95)
  })

  it('makePurchase maneja 409 stock insuficiente', async () => {
    inventoryApi.post.mockRejectedValue({
      response: {
        status: 409,
        data: {
          errors: [{ detail: 'Stock insuficiente. Disponible: 10, solicitado: 999' }],
        },
      },
    })

    const store = useProductsStore()
    store.inventory = { available: 10 }

    const result = await store.makePurchase('product-123', 999, 'idempotency-key')

    expect(result.success).toBe(false)
    expect(result.message).toContain('Stock insuficiente')
    expect(store.inventory.available).toBe(10)
  })

  it('makePurchase maneja timeout', async () => {
    inventoryApi.post.mockRejectedValue({ code: 'ECONNABORTED' })

    const store = useProductsStore()
    const result = await store.makePurchase('product-123', 5, 'idempotency-key')

    expect(result.success).toBe(false)
    expect(result.message).toContain('tardó demasiado')
  })

  // ── clearError ────────────────────────────────────────────────────────────

  it('clearError limpia el error', async () => {
    api.get.mockRejectedValue(new Error('Error'))

    const store = useProductsStore()
    await store.fetchProducts()

    expect(store.error).not.toBeNull()

    store.clearError()

    expect(store.error).toBeNull()
  })
})
