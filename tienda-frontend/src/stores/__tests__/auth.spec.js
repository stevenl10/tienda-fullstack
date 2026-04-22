import { setActivePinia, createPinia } from 'pinia'
import { describe, it, expect, beforeEach, vi } from 'vitest'
import { useAuthStore } from '@/stores/auth'
import api from '@/services/api'

vi.mock('@/services/api', () => ({
  default: {
    post: vi.fn(),
  },
}))

describe('Auth Store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    vi.clearAllMocks()
  })

  // ── Estado inicial ────────────────────────────────────────────────────────

  it('inicia sin token ni usuario', () => {
    const store = useAuthStore()
    expect(store.token).toBeNull()
    expect(store.user).toBeNull()
    expect(store.isAuthenticated).toBe(false)
  })

  // ── Login exitoso ─────────────────────────────────────────────────────────

  it('login exitoso guarda token y usuario', async () => {
    api.post.mockResolvedValue({
      data: {
        token: 'eyJhbGc.fake.token',
        type: 'Bearer',
        expiresIn: 86400,
      },
    })

    const store = useAuthStore()
    const result = await store.login('admin', 'admin123')

    expect(result.success).toBe(true)
    expect(store.token).toBe('eyJhbGc.fake.token')
    expect(store.user).toBe('admin')
    expect(store.isAuthenticated).toBe(true)
    expect(localStorage.getItem('token')).toBe('eyJhbGc.fake.token')
    expect(localStorage.getItem('user')).toBe('admin')
  })

  // ── Login fallido ─────────────────────────────────────────────────────────

  it('login fallido retorna error', async () => {
    api.post.mockRejectedValue({
      response: {
        data: { error: 'Credenciales inválidas' },
      },
    })

    const store = useAuthStore()
    const result = await store.login('admin', 'wrong')

    expect(result.success).toBe(false)
    expect(result.message).toBe('Credenciales inválidas')
    expect(store.isAuthenticated).toBe(false)
    expect(store.token).toBeNull()
  })

  // ── Logout ────────────────────────────────────────────────────────────────

  it('logout limpia token y usuario', async () => {
    api.post.mockResolvedValue({
      data: { token: 'fake-token', type: 'Bearer', expiresIn: 86400 },
    })

    const store = useAuthStore()
    await store.login('admin', 'admin123')

    expect(store.isAuthenticated).toBe(true)

    store.logout()

    expect(store.token).toBeNull()
    expect(store.user).toBeNull()
    expect(store.isAuthenticated).toBe(false)
    expect(localStorage.getItem('token')).toBeNull()
    expect(localStorage.getItem('user')).toBeNull()
  })

  // ── Persistencia ──────────────────────────────────────────────────────────

  it('recupera token del localStorage al iniciar', () => {
    localStorage.setItem('token', 'stored-token')
    localStorage.setItem('user', 'admin')

    const store = useAuthStore()

    expect(store.token).toBe('stored-token')
    expect(store.user).toBe('admin')
    expect(store.isAuthenticated).toBe(true)
  })

  // ── isAuthenticated computed ──────────────────────────────────────────────

  it('isAuthenticated es false cuando token es null', () => {
    const store = useAuthStore()
    expect(store.isAuthenticated).toBe(false)
  })

  it('isAuthenticated es true cuando hay token', async () => {
    api.post.mockResolvedValue({
      data: { token: 'valid-token', type: 'Bearer', expiresIn: 86400 },
    })

    const store = useAuthStore()
    await store.login('admin', 'admin123')

    expect(store.isAuthenticated).toBe(true)
  })
})
