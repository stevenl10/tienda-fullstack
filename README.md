# Tienda Fullstack 🛍️

Sistema de comercio electrónico con arquitectura de microservicios. Gestión de productos e inventario con compras en tiempo real.

## Tecnologías

| Capa | Tecnología |
|------|-----------|
| Frontend | Vue 3, Vite, Pinia, Tailwind CSS |
| Backend | Java 17, Spring Boot 3.3.5, Maven |
| Base de datos | PostgreSQL 16, Flyway |
| Resiliencia | Resilience4j (Circuit Breaker, Retry, Timeout) |
| Seguridad | JWT (HS256), API Key interna |
| Contenedores | Docker, Docker Compose |
| Tests | JUnit 5, Mockito, Vitest, Playwright |

---

## Estructura del Proyecto

```
tienda-fullstack/
├── products-service/        # Microservicio de productos (puerto 8081)
│   └── products-service/
│       ├── src/
│       ├── Dockerfile
│       └── pom.xml
├── inventory-service/       # Microservicio de inventario (puerto 8082)
│   └── inventory-service/
│       ├── src/
│       ├── Dockerfile
│       └── pom.xml
├── tienda-frontend/         # Frontend Vue 3 (puerto 80)
│   ├── src/
│   ├── e2e/
│   ├── Dockerfile
│   └── package.json
├── docs/
│   ├── diagrama-c4.html         # Diagrama C4 nivel 2
│   └── decisiones-tecnicas.md  # Justificación de decisiones
├── docker-compose.yml
└── README.md
```

---

## Cómo correr con Docker Compose

### Prerrequisitos

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) instalado y corriendo
- Puertos disponibles: `80`, `8081`, `8082`, `5432`, `5434`

### Levantar todo el sistema

```bash
# Clonar el repositorio
git clone <url-del-repositorio>
cd tienda-fullstack

# Levantar todos los servicios
docker-compose up --build
```

El primer build tarda varios minutos porque descarga imágenes y compila los proyectos Java. Los siguientes builds son más rápidos.

### Verificar que todo está corriendo

```bash
docker-compose ps
```

Debes ver 5 contenedores en estado `Up`:
- `products-db` — PostgreSQL puerto 5432
- `inventory-db` — PostgreSQL puerto 5434
- `products-service` — Spring Boot puerto 8081
- `inventory-service` — Spring Boot puerto 8082
- `tienda-frontend` — Nginx puerto 80

### Acceder a la aplicación

| Servicio | URL |
|---------|-----|
| Frontend | http://localhost:80 |
| Products Service API | http://localhost:8081 |
| Inventory Service API | http://localhost:8082 |
| Swagger Products | http://localhost:8081/swagger-ui/index.html |
| Swagger Inventory | http://localhost:8082/swagger-ui/index.html |
| Health Products | http://localhost:8081/actuator/health |
| Health Inventory | http://localhost:8082/actuator/health |

### Credenciales por defecto

```
Usuario: admin
Contraseña: admin123
```

### Detener el sistema

```bash
# Detener sin borrar datos
docker-compose down

# Detener y borrar bases de datos
docker-compose down -v
```

---

## Cómo correr en desarrollo local

### Prerrequisitos

- Java 17+
- Maven 3.8+
- Node.js 20+
- PostgreSQL 16 corriendo localmente
- Docker (opcional, para las bases de datos)

### Bases de datos con Docker

```bash
# Products DB
docker run -d \
  --name products-db \
  -e POSTGRES_DB=products_db \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 \
  postgres:16-alpine

# Inventory DB
docker run -d \
  --name inventory-db \
  -e POSTGRES_DB=inventory_db \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5434:5432 \
  postgres:16-alpine
```

### Products Service

```bash
cd products-service/products-service
mvn spring-boot:run
```

### Inventory Service

```bash
cd inventory-service/inventory-service
mvn spring-boot:run
```

### Frontend

```bash
cd tienda-frontend
npm install
npm run dev
```

Frontend disponible en `http://localhost:5173`

---

## Variables de Entorno

### Products Service

| Variable | Descripción | Valor por defecto |
|---------|-------------|-------------------|
| `SPRING_DATASOURCE_URL` | URL de conexión a PostgreSQL | `jdbc:postgresql://localhost:5432/products_db` |
| `SPRING_DATASOURCE_USERNAME` | Usuario de la base de datos | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de la base de datos | `postgres` |
| `JWT_SECRET` | Clave secreta para firmar JWT (mínimo 32 chars) | `super-secret-key-change-in-production-min32chars` |
| `JWT_EXPIRATION_MS` | Duración del token en milisegundos | `86400000` (24 horas) |
| `INTERNAL_API_KEY` | API Key para comunicación interna | `internal-api-key-secret` |

### Inventory Service

| Variable | Descripción | Valor por defecto |
|---------|-------------|-------------------|
| `SPRING_DATASOURCE_URL` | URL de conexión a PostgreSQL | `jdbc:postgresql://localhost:5434/inventory_db` |
| `SPRING_DATASOURCE_USERNAME` | Usuario de la base de datos | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de la base de datos | `postgres` |
| `JWT_SECRET` | Clave secreta para firmar JWT | `super-secret-key-change-in-production-min32chars` |
| `JWT_EXPIRATION_MS` | Duración del token en milisegundos | `86400000` (24 horas) |
| `PRODUCTS_SERVICE_URL` | URL del Products Service | `http://localhost:8081` |
| `PRODUCTS_SERVICE_API_KEY` | API Key para llamar al Products Service | `internal-api-key-secret` |

### Frontend

| Variable | Descripción | Valor por defecto |
|---------|-------------|-------------------|
| `VITE_PRODUCTS_URL` | URL del Products Service | `http://localhost:8081` |
| `VITE_INVENTORY_URL` | URL del Inventory Service | `http://localhost:8082` |

---

## Documentación API (Swagger)

Cada microservicio expone su documentación Swagger:

- **Products Service:** http://localhost:8081/swagger-ui/index.html
- **Inventory Service:** http://localhost:8082/swagger-ui/index.html

---

## Ejemplos curl

### Autenticación

```bash
# Login — obtener token JWT
curl -X POST http://localhost:8081/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "admin123"}'
```

Respuesta:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "type": "Bearer",
  "expiresIn": 86400
}
```

### Products Service

```bash
# Listar productos
curl http://localhost:8081/api/v1/products \
  -H "Authorization: Bearer <token>"

# Listar con filtros
curl "http://localhost:8081/api/v1/products?status=ACTIVE&search=camisa&sortBy=price&sortDir=asc&page=0&size=10" \
  -H "Authorization: Bearer <token>"

# Obtener producto por ID
curl http://localhost:8081/api/v1/products/<uuid> \
  -H "Authorization: Bearer <token>"

# Crear producto
curl -X POST http://localhost:8081/api/v1/products \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"sku": "CAM-001", "name": "Camisa Azul", "price": 29.99}'

# Actualizar producto (parcial)
curl -X PATCH http://localhost:8081/api/v1/products/<uuid> \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name": "Camisa Azul Premium", "price": 39.99}'

# Eliminar producto
curl -X DELETE http://localhost:8081/api/v1/products/<uuid> \
  -H "Authorization: Bearer <token>"

# Verificar si producto existe (uso interno)
curl http://localhost:8081/api/v1/products/<uuid>/exists \
  -H "X-Api-Key: internal-api-key-secret"
```

### Inventory Service

```bash
# Crear inventario para un producto
curl -X POST http://localhost:8082/api/v1/inventory \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"productId": "<uuid>", "available": 100}'

# Consultar inventario
curl http://localhost:8082/api/v1/inventory/<productId> \
  -H "Authorization: Bearer <token>"

# Actualizar stock
curl -X PATCH http://localhost:8082/api/v1/inventory/<productId> \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"available": 150}'

# Ejecutar compra
curl -X POST http://localhost:8082/api/v1/purchases \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: $(uuidgen)" \
  -d '{"productId": "<uuid>", "quantity": 5}'
```

### Health Checks

```bash
# Products Service
curl http://localhost:8081/actuator/health
curl http://localhost:8081/actuator/health/liveness
curl http://localhost:8081/actuator/health/readiness

# Inventory Service
curl http://localhost:8082/actuator/health
curl http://localhost:8082/actuator/health/liveness
curl http://localhost:8082/actuator/health/readiness
```

---

## Tests

### Backend

```bash
# Products Service
cd products-service/products-service
mvn clean test

# Con reporte de cobertura JaCoCo
mvn clean test jacoco:report
# Reporte en: target/site/jacoco/index.html

# Inventory Service
cd inventory-service/inventory-service
mvn clean test
```

### Frontend

```bash
cd tienda-frontend

# Tests unitarios con Vitest
npm run test:unit

# Tests unitarios con cobertura
npm run test:unit -- --coverage

# Tests E2E con Playwright
npx playwright test

# Ver reporte E2E
npx playwright show-report
```

---

## Resumen de Tests

| Servicio | Tipo | Tests |
|---------|------|-------|
| Products Service | Unitarios (Servicio) | 10 |
| Products Service | Unitarios (Controlador) | 14 |
| Products Service | Unitarios (Auth) | 4 |
| Products Service | Integración (H2) | 7 |
| Inventory Service | Unitarios (Servicio) | 8 |
| Inventory Service | Unitarios (Controlador) | 8 |
| Inventory Service | Unitarios (Purchases) | 6 |
| Inventory Service | Unitarios (ExceptionHandler) | 7 |
| Inventory Service | Integración (H2) | 7 |
| Frontend | Unitarios Vitest (Stores) | 19 |
| Frontend | Unitarios Vitest (Componentes) | 5 |
| Frontend | E2E Playwright | 4 |
| **Total** | | **99 tests** |

---

## Arquitectura

Ver [`docs/diagrama-c4.html`](docs/diagrama-c4.html) para el diagrama C4 nivel 2.

Ver [`docs/decisiones-tecnicas.md`](docs/decisiones-tecnicas.md) para la justificación de cada decisión técnica.

---

## Colección Postman

El archivo `tienda-fullstack-postman.json` en la raíz del proyecto contiene todos los endpoints configurados con:

- Variables automáticas — el token JWT se guarda automáticamente al hacer login
- El `product_id` se guarda automáticamente al crear un producto
- Casos de prueba incluidos — compra exitosa, idempotencia y stock insuficiente

Para importar: **Postman → Import → selecciona el archivo JSON**

---

## Características Implementadas

### Backend
- ✅ JSON:API en todas las respuestas y errores
- ✅ Paginación, filtros y ordenamiento en productos
- ✅ Migraciones con Flyway
- ✅ JWT real con firma HS256
- ✅ API Key para comunicación interna entre microservicios
- ✅ Rate limiting — 100 peticiones/minuto por IP
- ✅ Circuit Breaker + Retry + Timeout con Resilience4j
- ✅ Degradación graceful — 503 con mensaje claro si Products Service cae
- ✅ Logs estructurados con correlation-id (MDC)
- ✅ Health checks liveness y readiness (Actuator)
- ✅ Métricas con Spring Actuator
- ✅ Locking pesimista para compras concurrentes
- ✅ Locking optimista con @Version para productos
- ✅ Idempotencia con Idempotency-Key
- ✅ Evento InventoryChanged en log estructurado
- ✅ Bean Validation en todos los DTOs
- ✅ MapStruct para mapeo entre capas
- ✅ SKU único con respuesta 409

### Frontend
- ✅ Vue 3 + Vite + Pinia + Vue Router
- ✅ Autenticación JWT con persistencia en localStorage
- ✅ Guard de rutas — redirige al login si no autenticado
- ✅ Lista productos con paginación, filtros y búsqueda
- ✅ Detalle de producto con inventario en tiempo real
- ✅ Compra con idempotencia — protegida contra doble cobro
- ✅ Panel admin — CRUD productos e inventario
- ✅ 4 estados en cada vista — loading, error, empty, success
- ✅ Mensajes de error claros para 404, 409, 422 y timeouts
- ✅ Reintento manual en errores de red
- ✅ Cache de productos con expiración de 5 minutos
