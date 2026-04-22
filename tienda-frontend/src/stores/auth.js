import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import api from '@/services/api'

export const useAuthStore = defineStore('auth', () => {
  // ── Estado ────────────────────────────────────────────────────────────────
  const token = ref(localStorage.getItem('token') || null)
  const user = ref(localStorage.getItem('user') || null)

  // ── Getters ───────────────────────────────────────────────────────────────
  const isAuthenticated = computed(() => !!token.value)

  // ── Actions ───────────────────────────────────────────────────────────────
  async function login(username, password) {
    try {
      const response = await api.post('/api/v1/auth/login', {
        username,
        password,
      })

      const data = response.data
      token.value = data.token
      user.value = username

      localStorage.setItem('token', data.token)
      localStorage.setItem('user', username)

      return { success: true }
    } catch (error) {
      const message = error.response?.data?.error || 'Credenciales inválidas'
      return { success: false, message }
    }
  }

  function logout() {
    token.value = null
    user.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }

  return {
    token,
    user,
    isAuthenticated,
    login,
    logout,
  }
})
