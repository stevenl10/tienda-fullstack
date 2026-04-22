import { test, expect } from '@playwright/test'

const BASE_URL = 'http://localhost:5173'

async function login(page) {
  await page.goto(`${BASE_URL}/login`)
  await page.fill('input[type="text"]', 'admin')
  await page.fill('input[type="password"]', 'admin123')
  await page.click('button[type="submit"]')
  await page.waitForURL(`${BASE_URL}/`)
  await expect(page.locator('h1')).toContainText('Productos')
}

// ── Flujo 1: listar → detalle → compra exitosa ──────────────────────────────

test('flujo completo: listar productos → detalle → compra exitosa', async ({ page }) => {
  page.setDefaultTimeout(15000)

  await login(page)

  // Buscar Camisa Azul que tiene stock
  await page.fill('input[placeholder="Buscar por SKU o nombre..."]', 'Camisa Azul')
  await page.click('button:has-text("Buscar")')

  // Esperar resultados y hacer clic
  await expect(page.getByText('Camisa Azul')).toBeVisible()
  await page.getByText('Camisa Azul').click()

  // Verificar detalle
  await expect(page.getByText('Inventario disponible')).toBeVisible()

  // Esperar botón comprar
  await expect(page.getByText('Comprar ahora')).toBeVisible()
  await page.getByText('Comprar ahora').click()

  // Verificar vista de compra
  await expect(page.locator('h1').getByText('Confirmar compra')).toBeVisible()
  await expect(page.getByText('Total a pagar')).toBeVisible()

  // Confirmar compra
  await page
    .locator('button')
    .filter({ hasText: /Confirmar compra de/ })
    .click()

  // Verificar compra exitosa
  await expect(page.getByText('¡Compra exitosa!')).toBeVisible()
  await expect(page.getByText(/Compraste/)).toBeVisible()
})

// ── Flujo 2: stock insuficiente ─────────────────────────────────────────────

test('caso de error: stock insuficiente muestra mensaje claro', async ({ page }) => {
  page.setDefaultTimeout(15000)

  await login(page)

  // Buscar Camisa Azul
  await page.fill('input[placeholder="Buscar por SKU o nombre..."]', 'Camisa Azul')
  await page.click('button:has-text("Buscar")')
  await expect(page.getByText('Camisa Azul')).toBeVisible()
  await page.getByText('Camisa Azul').click()

  // Ir a comprar
  await expect(page.getByText('Comprar ahora')).toBeVisible()
  await page.getByText('Comprar ahora').click()

  // Verificar vista de compra
  await expect(page.locator('h1').getByText('Confirmar compra')).toBeVisible()

  // Ingresar cantidad enorme
  await page.locator('input[type="number"]').fill('99999')
  await page
    .locator('button')
    .filter({ hasText: /Confirmar compra de/ })
    .click()

  // Verificar mensaje de error
  await expect(page.getByText(/Stock insuficiente/)).toBeVisible()
})

// ── Flujo 3: guard de rutas ─────────────────────────────────────────────────

test('redirige al login cuando no está autenticado', async ({ page }) => {
  await page.goto(`${BASE_URL}/`)
  await expect(page).toHaveURL(`${BASE_URL}/login`)
  await expect(page.locator('h1')).toContainText('Tienda')
})

// ── Flujo 4: login con credenciales inválidas ───────────────────────────────

test('login con credenciales inválidas muestra error', async ({ page }) => {
  await page.goto(`${BASE_URL}/login`)
  await page.fill('input[type="text"]', 'admin')
  await page.fill('input[type="password"]', 'wrongpassword')
  await page.click('button[type="submit"]')
  await expect(page.locator('.bg-red-50')).toBeVisible({ timeout: 10000 })
})
