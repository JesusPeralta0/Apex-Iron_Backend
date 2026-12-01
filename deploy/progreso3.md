# Qué llevamos y qué nos falta

Aquí se resume el progreso actual del backend comparándolo con lo que teníamos pendiente en `progreso2.md`. **Los 5 módulos core (`Categoría`, `Producto`, `Usuario`, `Pedido`, `DetallePedido`), el soporte de `CORS`, el manejo global de errores, `/api/health` y la capa de `Autenticación / Seguridad (JWT + BCrypt)` ya quedaron completos, probados y documentados.**


## Resumen

| Módulo / Capa | Entidad | Repositorio | DTOs | Servicio | Endpoints REST | Pruebas | Estado |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **Pedido** | Listo | Listo | Listo | Listo | Listo | Listo | Completo e integrado |
| **DetallePedido** | Listo | Listo | Listo | Listo | Listo | Listo | Completo e integrado (`feature/detalle-pedido` ya se puede eliminar) |
| **Producto** | Listo | Listo (`@EntityGraph`) | Listo | Listo (`@Transactional`) | Listo (7 endpoints) | Listo (5 suites) | **Completo e integrado** (`feature/producto-api` integrada en PR #14) |
| **Categoría** | Listo | Listo (`findByCategoria`) | Listo | Listo (`@Transactional`) | Listo (6 endpoints) | Listo (5 suites) | **Completo e integrado** (ramas de César y Alann unificadas con ajustes y pruebas) |
| **Usuario** | Listo | Listo (`existsByCorreoIgnoreCase`, `findByCorreoIgnoreCase`) | Listo (`Request`, `Update`, `Response`) | Listo (`@Transactional` + `BCrypt` + propiedad) | Listo (5 endpoints CRUD) | Listo (5 suites) | **Completo e integrado** (contraseñas cifradas con BCrypt; `isAdmin` solo vía SQL directo en MySQL) |
| **Autenticación / Seguridad (JWT + BCrypt)** | — | — | Listo (`Login`, `Auth`) | Listo (`AuthService` + `JwtService`) | Listo (`/api/auth/register`, `/login`, `/me`) | Listo (3 suites) | **Completo e integrado** (`SecurityConfig`, `JwtAuthenticationFilter`, roles `isAdmin` y propiedad de recursos) |
| **CORS, Manejo global de errores y Health** | — | — | Listo (`ApiErrorResponse`) | — | Listo (`GET /api/health` + `CorsConfig` + `GlobalExceptionHandler`) | Listo (3 suites) | **Completo e integrado** (`CORS_ALLOWED_ORIGINS`, errores JSON estandarizados y `/api/health`) |
| **Despliegue CI/CD y Schema SQL** | — | — | — | — | — | — | **Listo** (`schema.sql`, `apexiron_db`, `CORS_ALLOWED_ORIGINS`, `JWT_SECRET` y `JWT_EXPIRATION_MS` configurados) |

Ahorita ya tenemos **186 pruebas pasando** (34 suites: subimos de 178 a 186 al agregar **8 pruebas nuevas** de `JwtServiceTest`, `AuthServiceTest` y `SecurityIntegrationTest`, además de actualizar `FlujoCompraIntegrationTest` y `GlobalExceptionHandlerTest` con autenticación real JWT + BCrypt).


## Contraste de avances por módulo frente al progreso2.md anterior

### 1. Módulo de Productos (`/api/productos`) Ya quedó completo
En `progreso2.md` teníamos `feature/producto-api` pendiente de revisión, integración y pruebas. Con el trabajo de Carla y Laura y los ajustes aplicados al integrarla, **ya tenemos listo, probado y documentado**:
-  DTOs completos (`ProductoRequestDTO` y `ProductoResponseDTO`, incluyendo `categoriaId` y `categoriaNombre`).
-  `ProductoRepository` actualizado con `@EntityGraph(attributePaths = {"categoria"})` en sus consultas (para evitar `LazyInitializationException` y consultas N+1), conservando `findByStockGreaterThan` y `existsByCategoria_IdCategoria`, y agregando `findByStockLessThanEqual` para filtrar productos agotados.
-  Capa de servicio (`ProductoService` y `ProductoServiceImpl`) con `@Transactional` (`readOnly = true` en lecturas) y validaciones completas:
  - Nombre obligatorio con máximo de 45 caracteres (alineado a `VARCHAR(45)`).
  - Descripción obligatoria, IDs mayores a cero y categoría existente.
  - Precio mayor a `0`, normalizado a 2 decimales y dentro del límite `DECIMAL(10, 2)`.
  - Stock no negativo y filtro `?disponibles=` funcionando tanto para `true` (con stock) como para `false` (agotados).
  - Borrado protegido (`409 Conflict` si el producto tiene detalles de pedido asociados).
-  `ProductoController` con los 7 endpoints REST y nombres explícitos en `@PathVariable` y `@RequestParam`:
  - `GET /api/productos` (filtros opcionales `?categoriaId=`, `?nombre=`, `?disponibles=true|false`)
  - `GET /api/productos/{idProducto}`
  - `GET /api/productos/categoria/{categoriaId}`
  - `POST /api/productos`
  - `PUT /api/productos/{idProducto}`
  - `PATCH /api/productos/{idProducto}/stock?stock={nuevoStock}`
  - `DELETE /api/productos/{idProducto}`
-  Pruebas unitarias y de repositorio (5 clases, 29 pruebas nuevas pasando) y documentación actualizada en `deploy/endpoints.md`.

> **Limpieza de ramas:** Ya podemos eliminar las ramas obsoletas `feature/producto` (anterior a PR #8, reintroduce `detalle_id_detalle`) y `feature/detalle-pedido` (ya integrada en PR #13) para evitar confusiones.


### 2. Módulo de Categorías (`/api/categorias`) Ya quedó completo
En `progreso2.md` solo teníamos los DTOs y el servicio en `feature/categoria-dto-servicio` (César) y faltaba el controlador y las pruebas. Al unificar la base de César con el controlador y pruebas de Alann (`feature/categoria-producto`), **ya tenemos listo, probado y documentado**:
-  DTOs completos (`CategoriaRequestDTO` y `CategoriaResponseDTO`) y consulta auxiliar `findByCategoria` en `CategoriaRepository`.
-  Capa de servicio (`CategoriaService` y `CategoriaServiceImpl`) con `@Transactional` (`readOnly = true` en lecturas) y validaciones completas:
  - Campos obligatorios con `.trim()`, límites exactos de la tabla (`categoria` máx. 80, `nombre` máx. 45) y rechazo de `idCategoria <= 0` (`400 Bad Request`).
  - Borrado protegido (`409 Conflict`) validando con `productoRepository.existsByCategoria_IdCategoria(idCategoria)` para no cargar toda la lista `LAZY` de productos en memoria.
-  `CategoriaController` adaptado a DTOs con los 6 endpoints REST y nombres explícitos en `@PathVariable`:
  - `GET /api/categorias`
  - `GET /api/categorias/{idCategoria}`
  - `GET /api/categorias/tipo/{categoria}`
  - `POST /api/categorias`
  - `PUT /api/categorias/{idCategoria}`
  - `DELETE /api/categorias/{idCategoria}`
-  Se conservaron intactos `build.gradle` (manteniendo H2 para pruebas/CI) y `application.properties`.
-  Pruebas unitarias y de repositorio (5 clases, 24 pruebas nuevas pasando — incluyendo las pruebas de controlador de Alann adaptadas a DTOs) y documentación actualizada en `deploy/endpoints.md`.

> **Nota:** Integrado en `develop` (PR #15); las ramas `feature/categoria-dto-servicio` y `feature/categoria-producto` ya se pueden eliminar.

---

### 3. Módulo de Usuarios (`/api/usuarios`) Ya quedó completo
Respecto a `progreso2.md`, con el trabajo de Raúl y Yessica en `feat/usuarios-endpoints` y las correcciones aplicadas al integrarlo (PR #16), **ya tenemos listo, probado y documentado**:
-  `GET /api/usuarios`, `GET /api/usuarios/{id}`, `POST /api/usuarios`, `PUT /api/usuarios/{id}` y `DELETE /api/usuarios/{id}` con nombres explícitos en `@PathVariable("id")`, rutas normalizadas (`"/{id}"`) y sin imports duplicados ni `try/catch` redundante.
-  DTOs completos: `UsuarioRequestDTO` (con `@Pattern` actualizado para permitir caracteres especiales sin espacios y mensaje en español), `UsuarioUpdateRequestDTO` (permite editar perfil con `contrasena` opcional) y `UsuarioResponseDTO` (sin exponer la contraseña).
-  `UsuarioRepository` actualizado con `existsByCorreoIgnoreCase` y `findByCorreoIgnoreCase`, y `PedidoRepository` con `existsByUsuario_Id` para evitar cargar listas en memoria al eliminar.
-  `UsuarioService` con `@Transactional` (`readOnly = true` en lecturas), normalización de correo antes de validar duplicados, comparación `equalsIgnoreCase`, validación de IDs inválidos (`400 Bad Request`), protección de propiedad (`403 Forbidden`) y protección `409 Conflict` al eliminar usuarios con pedidos asociados.
-  `deploy/schema.sql` alineado (`correo VARCHAR(100)` y `telefono VARCHAR(10)`) y base de datos `apexiron_db` confirmada en `src/main/resources/application.properties`.
-  Contraseñas cifradas con `BCryptPasswordEncoder` tanto al registrar como al actualizar, con `isAdmin` siempre bloqueado en `false` desde la API (solo modificable mediante query directo en MySQL).
-  Pruebas unitarias, de repositorio, de controlador y de integración (22 pruebas pasando) y documentación actualizada en `deploy/endpoints.md`.

---

### 4. Módulos ya completos e integrados (`Pedido` y `DetallePedido`)
-  **Pedidos (`/api/pedidos`)** y **Detalles de Pedido (`/api/detalles-pedido`)** siguen completos, estables y pasando todas sus pruebas (6 y 4 suites respectivamente).
-  Solo queda pendiente confirmar si más adelante agregaremos estados controlados (`Enum`), cálculo de `total` del pedido o creación de pedido + detalles en una sola transacción (checkout).

---

### 5. Seguridad, Autenticación y Roles (`Spring Security` + `JWT` + `BCrypt`) Ya quedó completo
- [x] Activadas las dependencias `spring-boot-starter-security`, `spring-boot-starter-security-test` y `jjwt` (`0.13.0`) en `build.gradle`.
- [x] Implementada la infraestructura JWT (`AuthenticatedUser`, `JwtService`, `JwtAuthenticationFilter`, `SecurityUtils`) y cifrado `BCryptPasswordEncoder` en `AuthService` y `UsuarioService`.
- [x] Configurado `SecurityConfig` sin estado (`STATELESS`), CORS integrado, respuestas JSON `401`/`403` con `ApiErrorResponse`, catálogo público en lectura (`GET`), administración exclusiva para `isAdmin = true` y protección de propiedad sobre perfiles, pedidos y detalles.
- [x] Implementados los endpoints de autenticación (`AuthController` + `AuthService` + `LoginRequestDTO` + `AuthResponseDTO`):
  - `POST /api/auth/register` registra cliente (`isAdmin = false` siempre, sin exponer cambio de rol por API), cifra contraseña y devuelve JWT + datos del usuario.
  - `POST /api/auth/login` valida credenciales con BCrypt y devuelve JWT + datos del usuario.
  - `GET /api/auth/me` devuelve datos frescos del usuario autenticado para restaurar sesión en el frontend.
- [x] Regla de seguridad de `isAdmin`: únicamente modificable mediante consulta directa en MySQL (`UPDATE usuario SET is_admin = 1 WHERE correo = '...';`), nunca mediante endpoint.
- [x] Agregadas las variables `JWT_SECRET` y `JWT_EXPIRATION_MS` en `application.properties`, `application-prod.properties` y `.github/workflows/deploy-master.yml`.


### 6. CORS, Manejo global de errores y Chequeo de salud Ya quedó completo
- [x] **CORS configurado (`CorsConfig`)**: orígenes configurables vía `app.cors.allowed-origins` / `CORS_ALLOWED_ORIGINS` en `application.properties`, `application-prod.properties` y `.github/workflows/deploy-master.yml`, exponiendo también `CorsConfigurationSource` para reutilizarlo al activar Spring Security.
- [x] **Manejo global de excepciones (`GlobalExceptionHandler` + `ApiErrorResponse`)**: respuestas JSON uniformes para `400` (incluyendo detalle por campo en `@Valid`, JSON mal formado, parámetros faltantes y tipos inválidos), `404`, `405`, `409` y `500` seguro sin exponer trazas internas.
- [x] **Endpoint de salud (`GET /api/health` en `HealthController`)**: devuelve `200 OK` con `status: "UP"`, servicio y `timestamp`.
- [x] **Pruebas agregadas**: `CorsConfigTest`, `GlobalExceptionHandlerTest` y `HealthControllerTest` (8 pruebas nuevas pasando).


### 7. Pruebas de integración, validación con Frontend y despliegue final — Casi listo
- [x] Agregar pruebas de integración del flujo completo de compra autenticado (`FlujoCompraIntegrationTest`).
- [x] Agregar pruebas de integración de autenticación, roles y permisos (`SecurityIntegrationTest`: `401` sin token, `403` sin rol admin, acceso propio vs ajeno, cifrado BCrypt y bloqueo de escalación de `isAdmin`).
- [x] Mantener actualizados `deploy/endpoints.md` y `deploy/schema.sql`.
- [ ] Confirmar con el equipo de Frontend si `Producto` y `deploy/schema.sql` necesitan columna de imagen (`imagen_url`).
- [ ] Verificar secrets en GitHub Actions (`JWT_SECRET`, `CORS_ALLOWED_ORIGINS`, `DB_*`, `SSH_*`) y realizar el primer merge `develop -> master` para desplegar en el servidor AlmaLinux.


## Orden sugerido para continuar como equipo

1. **Pruebas manuales en local con Postman/Bruno** sobre MySQL (`apexiron_db` + `deploy/schema.sql`) verificando login, JWT, roles y CRUDs.
2. **Integrar pruebas reales con el Frontend** y confirmar si `Producto` requiere columna `imagen_url`.
3. **Limpiar ramas ya integradas/obsoletas** en GitHub y configurar secrets (`JWT_SECRET` y `CORS_ALLOWED_ORIGINS`) antes de hacer merge `develop -> master`.
