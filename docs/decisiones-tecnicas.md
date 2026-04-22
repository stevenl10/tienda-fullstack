# Decisiones Técnicas — Tienda Fullstack

## 1. Base de Datos — PostgreSQL sobre MongoDB

**Decisión:** PostgreSQL 16 para ambos microservicios.

**Justificación:**
- El dominio tiene relaciones claras entre productos e inventario que se benefician de un modelo relacional.
- Las compras concurrentes requieren transacciones ACID — si dos usuarios compran el mismo producto al mismo tiempo, solo uno puede tener éxito sin dejar el stock negativo.
- `SELECT FOR UPDATE` (locking pesimista) es una característica nativa de PostgreSQL que serializa escrituras en la misma fila.
- MongoDB no garantiza consistencia fuerte en operaciones concurrentes sin configuración adicional compleja.

---

## 2. Locking Pesimista para Compras

**Decisión:** `SELECT FOR UPDATE` en el repositorio de inventario mediante `@Lock(LockModeType.PESSIMISTIC_WRITE)`.

**Justificación:**
- En compras hay alta probabilidad de conflicto simultáneo — muchos usuarios pueden intentar comprar el mismo producto.
- El locking optimista (`@Version`) reintentaría y fallaría frecuentemente bajo carga alta.
- El locking pesimista bloquea la fila durante la transacción garantizando que solo un hilo modifica el stock a la vez.
- El costo del bloqueo es aceptable porque las transacciones de compra son cortas (< 100ms).

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT i FROM Inventory i WHERE i.productId = :productId")
Optional<Inventory> findByProductIdWithLock(@Param("productId") UUID productId);
```

---

## 3. Locking Optimista para Productos

**Decisión:** `@Version` de Hibernate en la entidad Product.

**Justificación:**
- Las actualizaciones de productos son poco frecuentes y con baja probabilidad de conflicto simultáneo.
- El locking optimista no bloquea la fila — permite lecturas concurrentes sin degradar el rendimiento.
- Si dos administradores editan el mismo producto simultáneamente, el segundo recibe un error claro en vez de sobrescribir silenciosamente los cambios del primero.

---

## 4. Idempotencia con Idempotency-Key

**Decisión:** Header `Idempotency-Key` con constraint `UNIQUE` en base de datos.

**Justificación:**
- En redes inestables el cliente puede reintentar una compra sin saber si la primera llegó al servidor.
- Sin idempotencia el stock se descontaría dos veces por el mismo pedido — problema crítico en e-commerce.
- El cliente genera un UUID antes de enviar y lo reutiliza en cada reintento.
- La constraint `UNIQUE` en `idempotency_key` garantiza que aunque dos peticiones lleguen simultáneamente, solo una puede insertarse — la segunda falla con error de duplicado antes de tocar el inventario.

```sql
idempotency_key VARCHAR(255) UNIQUE NOT NULL
```

---

## 5. Circuit Breaker con Resilience4j

**Decisión:** Resilience4j con circuit breaker, retry y timeout para la comunicación entre Inventory Service y Products Service.

**Justificación:**
- Es la librería oficial de resiliencia para Spring Boot 3 — reemplaza a Hystrix que está en mantenimiento.
- Integra tres patrones en una sola dependencia con configuración declarativa por YAML.
- Si Products Service cae, el circuit breaker se abre y Inventory Service responde inmediatamente con 503 en vez de esperar timeouts en cascada que degradan todo el sistema.

**Configuración:**
```yaml
resilience4j:
  circuitbreaker:
    instances:
      products-service:
        sliding-window-size: 10
        failure-rate-threshold: 50        # 50% fallos abre el circuito
        wait-duration-in-open-state: 10s  # espera 10s antes de half-open
  retry:
    instances:
      products-service:
        max-attempts: 3
        wait-duration: 500ms
  timelimiter:
    instances:
      products-service:
        timeout-duration: 5s
```

---

## 6. JWT Stateless para Autenticación

**Decisión:** JWT con firma HS256 para autenticación del frontend.

**Justificación:**
- Los microservicios no comparten sesión ni estado — cada servicio valida el token independientemente sin llamadas adicionales.
- JWT permite escalar horizontalmente sin necesidad de sesiones compartidas o almacenamiento centralizado.
- El token tiene expiración de 24 horas y la clave secreta es configurable por variable de entorno.
- Stateless significa que el servidor no guarda nada — cualquier instancia puede validar cualquier token.

---

## 7. API Key para Comunicación Interna

**Decisión:** Header `X-Api-Key` para llamadas entre microservicios (Inventory → Products).

**Justificación:**
- El Inventory Service no es un usuario humano — hacer login para obtener JWT añade latencia y complejidad innecesaria.
- La API Key es simple, estática y suficiente para comunicación interna en la misma red privada.
- El endpoint `/exists` es público para el filtro de seguridad pero protegido por la API Key — sin ella la respuesta es 403.
- En producción estaría en un secret manager (AWS Secrets Manager, HashiCorp Vault) y rotaría periódicamente.

---

## 8. Pinia sobre Vuex para Estado en Frontend

**Decisión:** Pinia como manejador de estado global en Vue 3.

**Justificación:**
- Pinia es el manejador de estado oficial recomendado por el equipo de Vue para Vue 3 — Vuex está en mantenimiento.
- Más simple que Vuex — no tiene mutations, solo state, getters y actions en una sola definición.
- Soporte nativo para TypeScript y DevTools integradas sin configuración adicional.
- Composition API nativa — el store se escribe igual que un composable de Vue 3.
- Cache de productos implementado en el store con TTL de 5 minutos para reducir llamadas al backend.

---

## 9. Flyway para Migraciones de Base de Datos

**Decisión:** Flyway para control de versiones del esquema de base de datos.

**Justificación:**
- Las migraciones son versionadas y reproducibles — cualquier ambiente (desarrollo, Docker, CI/CD) arranca con el mismo esquema.
- Se ejecuta automáticamente al iniciar el servicio — no requiere pasos manuales ni scripts externos.
- El historial de migraciones queda registrado en `flyway_schema_history` — auditable y reversible.
- Compatible con Testcontainers para tests de integración que levantan PostgreSQL real.

---

## 10. MapStruct para Mapeo entre Capas

**Decisión:** MapStruct para conversión entre entidades JPA y DTOs.

**Justificación:**
- Genera código en tiempo de compilación — sin reflexión en runtime como ModelMapper, más rápido y seguro.
- Errores de mapeo detectables en compilación — si un campo cambia de nombre el build falla inmediatamente.
- `@MappingTarget` permite actualizaciones parciales (PATCH) sin copiar campos nulos — esencial para la semántica correcta de PATCH.
- `NullValuePropertyMappingStrategy.IGNORE` garantiza que campos no enviados en el PATCH no sobrescriban valores existentes.

---

## 11. JSON:API como Formato de Respuesta

**Decisión:** Formato JSON:API para todas las respuestas y errores del API.

**Justificación:**
- Formato estándar y predecible — el frontend siempre sabe dónde están los datos (`data.attributes`) y los errores (`errors[].detail`).
- Separa la metadata de paginación (`meta`) de los datos (`data`) — el frontend puede acceder a `total`, `page` y `totalPages` sin parsear el cuerpo principal.
- Los errores incluyen `status`, `title` y `detail` — mensajes descriptivos que el frontend puede mostrar directamente al usuario.
- Facilita la evolución del API — nuevos campos van en `attributes` sin romper contratos existentes.

---

## 12. Docker Compose para Orquestación Local

**Decisión:** Docker Compose para levantar todo el sistema con un solo comando.

**Justificación:**
- Reproducibilidad — cualquier desarrollador puede levantar el sistema completo sin instalar PostgreSQL, Java o Node localmente.
- Health checks en las bases de datos garantizan que los servicios Spring Boot no arrancan hasta que PostgreSQL esté listo.
- Variables de entorno en el Compose permiten configurar cada servicio sin tocar el código.
- `depends_on` con `condition: service_healthy` garantiza el orden correcto de arranque.
