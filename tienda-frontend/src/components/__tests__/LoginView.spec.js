import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { describe, it, expect, beforeEach, vi } from 'vitest'
import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '@/views/LoginView.vue'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: LoginView },
    { path: '/', name: 'products', component: { template: '<div>Home</div>' } },
  ],
})

describe('LoginView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('renderiza el formulario correctamente', async () => {
    const wrapper = mount(LoginView, {
      global: { plugins: [router] },
    })

    expect(wrapper.find('h1').text()).toBe('Tienda')
    expect(wrapper.find('input[type="text"]').exists()).toBe(true)
    expect(wrapper.find('input[type="password"]').exists()).toBe(true)
    expect(wrapper.find('button[type="submit"]').text()).toBe('Iniciar sesión')
  })

  it('muestra error cuando campos están vacíos', async () => {
    const wrapper = mount(LoginView, {
      global: { plugins: [router] },
    })

    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.text()).toContain('Por favor completa todos los campos')
  })

  it('llama al store login con credenciales correctas', async () => {
    const wrapper = mount(LoginView, {
      global: { plugins: [router] },
    })

    const store = useAuthStore()
    store.login = vi.fn().mockResolvedValue({ success: true })

    await wrapper.find('input[type="text"]').setValue('admin')
    await wrapper.find('input[type="password"]').setValue('admin123')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(store.login).toHaveBeenCalledWith('admin', 'admin123')
  })

  it('muestra error cuando login falla', async () => {
    const wrapper = mount(LoginView, {
      global: { plugins: [router] },
    })

    const store = useAuthStore()
    store.login = vi.fn().mockResolvedValue({
      success: false,
      message: 'Credenciales inválidas',
    })

    await wrapper.find('input[type="text"]').setValue('admin')
    await wrapper.find('input[type="password"]').setValue('wrong')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.text()).toContain('Credenciales inválidas')
  })

  it('deshabilita botón mientras carga', async () => {
    const wrapper = mount(LoginView, {
      global: { plugins: [router] },
    })

    const store = useAuthStore()
    let resolveLogin
    store.login = vi.fn().mockImplementation(
      () =>
        new Promise((resolve) => {
          resolveLogin = resolve
        }),
    )

    await wrapper.find('input[type="text"]').setValue('admin')
    await wrapper.find('input[type="password"]').setValue('admin123')
    await wrapper.find('form').trigger('submit')
    await wrapper.vm.$nextTick()

    expect(wrapper.find('button[type="submit"]').element.disabled).toBe(true)

    resolveLogin({ success: true })
    await flushPromises()
  })
})
