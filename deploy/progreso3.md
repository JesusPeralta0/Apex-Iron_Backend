# Qué llevamos y qué nos falta

Aquí se resume el progreso actual del backend comparándolo con lo que teníamos pendiente en `progreso2.md`. Se muestra tanto lo que **ya quedó integrado y probado** (incluyendo el cierre e integración de **Productos**) como los **avances que ya subimos en las demás ramas** (con los ajustes concretos para poder integrarlas sin romper pruebas ni conflictos).


## Resumen

| Módulo / Capa | Entidad | Repositorio | DTOs | Servicio | Endpoints REST | Pruebas | Estado |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **Pedido** | Listo | Listo | Listo | Listo | Listo | Listo | Completo e integrado |
| **DetallePedido** | Listo | Listo | Listo | Listo | Listo | Listo | Completo e integrado (`feature/detalle-pedido` ya se puede eliminar) |
| **Producto** | Listo | Listo (`@EntityGraph`) | Listo | Listo (`@Transactional`) | Listo (7 endpoints) | Listo (5 suites) | **Completo e integrado** (rama `feature/producto-api` integrada con ajustes y pruebas) |
| **Categoría** | Listo | En rama (César) | En rama (César) | En 2 ramas (conflicto) | En rama (Alann) | En rama (Alann) | Avanzado en `feature/categoria-dto-servicio` y `feature/categoria-producto` (falta unificar) |
| **Usuario** | Listo | Listo | En rama (en revisión) | En rama (completo, con ajustes) | En rama (CRUD completo, con ajustes) | Pendiente | Muy avanzado en `feat/usuarios-endpoints` (faltan correcciones puntuales y pruebas) |
| **Autenticación / Seguridad (JWT + BCrypt)** | — | — | Pendiente | Pendiente | Pendiente | Pendiente | Pendiente |
| **CORS, Manejo global de errores y Health** | — | — | — | — | Pendiente | Pendiente | Pendiente |
| **Despliegue CI/CD y Schema SQL** | — | — | — | — | — | — | Base lista (alinear longitudes de `usuario` en `schema.sql` y agregar vars de JWT/CORS cuando existan) |

Ahorita ya tenemos **124 pruebas pasando** (subimos de 95 a 124 al integrar **29 pruebas nuevas** del módulo de Productos junto con Pedido, DetallePedido y relaciones JPA entre las 5 entidades).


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


### 2. Módulo de Categorías (`/api/categorias`) Avanzado en dos ramas (requiere unificación)
En `progreso2.md` solo teníamos los DTOs y el servicio en `feature/categoria-dto-servicio` (César). Desde entonces, Alann también avanzó con `CategoriaController` y `CategoriaControllerTest` en `feature/categoria-producto`, pero **ambas ramas chocan en `CategoriaService.java`** porque usan diseños distintos:
-  En `feature/categoria-dto-servicio` (César): DTOs (`CategoriaRequestDTO` y `CategoriaResponseDTO`), `findByCategoria`, interfaz `CategoriaService` y `CategoriaServiceImpl` con validaciones y `@Transactional` (alineado al estándar del proyecto).
-  En `feature/categoria-producto` (Alann): `CategoriaController` (`/api/categorias` con `GET`, `GET/{id}`, `POST`, `PUT/{id}`, `DELETE/{id}`) y 9 pruebas `@WebMvcTest` en `CategoriaControllerTest`, pero usando la entidad `Categoria` directamente sin DTOs ni validaciones.

**Qué nos falta / debemos corregir en este módulo antes de integrar:**
- [ ] Unificar el módulo tomando `feature/categoria-dto-servicio` (César) como base y adaptando `CategoriaController` y `CategoriaControllerTest` (Alann) para usar `CategoriaRequestDTO` / `CategoriaResponseDTO` e inyectar la interfaz `CategoriaService`.
- [ ] **Restaurar `testRuntimeOnly 'com.h2database:h2'` en `build.gradle`** (se eliminó en `feature/categoria-producto`, lo cual rompería las pruebas y el CI).
- [ ] Revertir el cambio accidental en `src/main/resources/application.properties`.
- [ ] Exponer el endpoint de búsqueda por grupo/tipo de categoría (`GET /api/categorias/tipo/{categoria}` o query param) usando `obtenerPorCategoria`, y usar `@PathVariable("id")` explícito.
- [ ] En `CategoriaServiceImpl`: validar `idCategoria <= 0` y aprovechar `productoRepository.existsByCategoria_IdCategoria(idCategoria)` (ya integrado con Productos) al eliminar.
- [ ] Agregar `CategoriaServiceImplTest` y verificar que `./gradlew test` pase completo.

---

### 3. Módulo de Usuarios (`/api/usuarios`) Muy avanzado en `feat/usuarios-endpoints` (ajustes puntuales)
Respecto a `progreso2.md`, Raúl y Yessica **ya avanzaron bastante** en `feat/usuarios-endpoints`:
-  `GET /api/usuarios`, `GET /api/usuarios/{id}` y `POST /api/usuarios` ya usan `UsuarioRequestDTO` y `UsuarioResponseDTO` (sin exponer la contraseña en respuestas ni en `toString()`).
-  Ya se agregaron los endpoints faltantes del CRUD: `PUT /api/usuarios/{id}` y `DELETE /api/usuarios/{id}` (con validación `409 Conflict` si el usuario tiene pedidos asociados).

**Qué nos falta / debemos corregir en este módulo antes de integrar:**
- [ ] **Alinear longitudes de columnas con `deploy/schema.sql`**: en `Usuario.java` se cambió `correo` a `100` y `telefono` a `10`, mientras `deploy/schema.sql` sigue en `45` (en producción corre `ddl-auto=validate` y MySQL truncaría/rechazaría correos largos).
- [ ] **Ajustar el `@Pattern` de `contrasena` en `UsuarioRequestDTO`**: el regex actual bloquea caracteres especiales (como `!@#$._-`) y no tiene mensaje personalizado en español. También evaluar si `PUT` requiere contraseña obligatoria o conviene un DTO de actualización separado.
- [ ] **Corregir `UsuarioService.java`**: normalizar el correo (`.trim().toLowerCase()`) *antes* de consultar `existsByCorreo(...)` en `addUsuario`, usar `equalsIgnoreCase` en `updateUsuario`, quitar `@Valid @RequestBody` de la firma del servicio y agregar `@Transactional`.
- [ ] **Limpiar `UsuarioController.java`**: quitar imports duplicados (`UsuarioRequestDTO` y `Valid`), usar rutas con `/` inicial (`"/{id}"`) y `@PathVariable("id")`, y limpiar el `catch (DataIntegrityViolationException)` inalcanzable en `addUsuario`.
- [ ] Revertir el cambio accidental en `src/main/resources/application.properties`.
- [ ] Agregar `UsuarioServiceTest` y `UsuarioControllerTest`, e integrar la rama a `develop`.
- [ ] Encriptar contraseñas con `BCryptPasswordEncoder` cuando activemos Spring Security.

---

### 4. Módulos ya completos e integrados (`Pedido` y `DetallePedido`)
-  **Pedidos (`/api/pedidos`)** y **Detalles de Pedido (`/api/detalles-pedido`)** siguen completos, estables y pasando todas sus pruebas (6 y 4 suites respectivamente).
-  Solo queda pendiente confirmar si más adelante agregaremos estados controlados (`Enum`), cálculo de `total` del pedido o creación de pedido + detalles en una sola transacción (checkout).

---

### 5. Seguridad, Autenticación y Roles (`Spring Security` + `JWT`) Pendiente
En `build.gradle`, seguimos teniendo comentadas las dependencias de `spring-boot-starter-security` y `jjwt`. Para iniciar sesión y proteger rutas administrativas **nos falta**:
- [ ] Activar `spring-boot-starter-security` y `jjwt` en `build.gradle`.
- [ ] Implementar la infraestructura JWT (`JwtService`, `JwtAuthenticationFilter` y `AuthenticatedUser`) y `PasswordEncoder` (`BCryptPasswordEncoder`).
- [ ] Configurar `SecurityConfig` (sesión stateless, rutas públicas del catálogo y login/registro, rutas protegidas para usuarios autenticados y rutas exclusivas para `isAdmin = true`).
- [ ] Implementar los endpoints de autenticación (`AuthController` + `AuthService` + `LoginRequestDTO` + `AuthResponseDTO`):
  - `POST /api/auth/register` registrar usuario (`isAdmin = false`), encriptar contraseña y devolver JWT + datos del usuario.
  - `POST /api/auth/login` validar credenciales y devolver JWT + datos del usuario.
  - `GET /api/auth/me` devolver datos del usuario autenticado para restaurar sesión en el frontend.
- [ ] Proteger el acceso a datos ajenos (que un usuario normal solo consulte/edite su propio perfil y sus propios pedidos, salvo que sea admin).
- [ ] Agregar las variables `JWT_SECRET` y `JWT_EXPIRATION_MS` en `application.properties`, `application-prod.properties` y `.github/workflows/deploy-master.yml`.


### 6. CORS, Manejo global de errores y Chequeo de salud Pendiente
Para conectar sin fricción con el frontend y monitorear el servidor **nos falta**:
- [ ] **Configurar CORS** (`CORS_ALLOWED_ORIGINS`).
- [ ] **Manejo global de excepciones** (`GlobalExceptionHandler` + `ApiErrorResponse`) para estandarizar respuestas `400` (incluyendo errores de `@Valid`), `401`, `403`, `404`, `405`, `409`.
- [ ] **Endpoint de salud** (`GET /api/health` en `HealthController`).


### 7. Pruebas de integración, validación con Frontend y despliegue final — Pendiente
- [ ] Confirmar con el equipo de Frontend si `Producto` y `deploy/schema.sql` necesitan columna de imagen (`imagen_url`).
- [ ] Agregar pruebas de integración del flujo completo de compra (`Categoría -> Producto -> Usuario -> Pedido -> DetallePedido -> control de stock -> eliminaciones`).
- [ ] Agregar pruebas de integración de autenticación, roles y permisos (`401` sin token, `403` sin rol admin, acceso propio vs ajeno).
- [ ] Mantener actualizados `deploy/endpoints.md` y `deploy/schema.sql` conforme integremos Categorías, Usuarios y Seguridad.
- [ ] Verificar secrets en GitHub Actions y realizar el primer merge `develop -> master` para desplegar en el servidor AlmaLinux.


## Orden sugerido para continuar como equipo

1. **Limpiar ramas obsoletas** (`feature/detalle-pedido` y `feature/producto`) y subir la integración de **Productos** a `develop`.
2. **Unificar e integrar Categorías** (César + Alann sobre `feature/categoria-dto-servicio`, manteniendo H2 y sumando pruebas de servicio y controlador).
3. **Corregir e integrar Usuarios** (`feat/usuarios-endpoints` con ajustes de validación, correo, `schema.sql` y pruebas unitarias).
4. **Integrar CORS, manejo global de errores y `/api/health`** para desbloquear pruebas reales con el frontend.
5. **Activar Seguridad (BCrypt + JWT + roles `isAdmin`)** y los endpoints de `/api/auth`.
6. **Correr pruebas de integración completas** y actualizar el workflow de despliegue con las variables finales antes de pasar a `master`.
