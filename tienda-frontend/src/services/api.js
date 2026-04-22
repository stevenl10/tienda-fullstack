import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_PRODUCTS_URL || 'http://localhost:8081',
  timeout: 5000,
  headers: {
    'Content-Type': 'application/json',
  },
})

// Interceptor de request - agrega el token JWT automáticamente
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// Interceptor de response - maneja errores globalmente
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  },
)

export default api

// Cliente separado para Inventory Service
export const inventoryApi = axios.create({
  baseURL: import.meta.env.VITE_INVENTORY_URL || 'http://localhost:8082',
  timeout: 5000,
  headers: {
    'Content-Type': 'application/json',
  },
})

inventoryApi.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

inventoryApi.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  },
)
