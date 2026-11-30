# Qué tenemos y qué nos falta

Aqui se resume el estado actual de `develop` y detalla **todo lo que nos falta completar (según mi perspectiva, y a considración de ustedes)** para alcanzar la versión funcional completa del lista para integrarse con el frontend y producción (el server).



## Resumen rápido del estado actual

| Módulo / Capa | Entidad | Repositorio | DTOs | Servicio | Endpoints REST | Pruebas | Estado |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **Pedido** | Listo | Listo | Listo | Listo | Listo | Listo | Completo (módulo mio y del rodri) |
| **Usuario** | Listo | Listo | Falta | Parcial | Parcial (`GET`, `GET/{id}`, `POST`) | Falta | En progreso |
| **Categoría** | Listo | Listo | Falta | Falta | Falta | Falta | Pendiente |
| **Producto** | Listo | Listo | Falta | Falta | Falta | Falta | Pendiente |
| **DetallePedido** | Listo | Listo | Falta | Falta | Falta | Falta | Pendiente |
| **Autenticación / Seguridad (JWT + BCrypt)** | — | — | Falta | Falta | Falta | Falta | Pendiente |
| **CORS, Manejo global de errores y Health** | — | — | — | — | Falta | Falta | Pendiente |
| **Despliegue CI/CD y Schema SQL** | — | — | — | — | — | — | Base lista (falta agregar vars de JWT/CORS cuando existan) |

Hasta el momento el proyecto compila sin errores y pasan **64 pruebas** (mi módulo completo de `Pedido` y las pruebas de relaciones JPA entre las 5 entidades).



## Qué nos falta implementar como equipo

### 1. Módulo de Categorías (`/api/categorias`)
Ya tenemos la entidad `Categoria` (con su relación `@OneToMany` hacia `Producto`) y `CategoriaRepository`, pero **nos falta**:
-  Crear los DTOs (`CategoriaRequestDTO` y `CategoriaResponseDTO`).
-  Implementar la capa de servicio (`CategoriaService` y `CategoriaServiceImpl`) con validaciones de campos obligatorios y longitudes máximas.
- [ ] Implementar `CategoriaController` con sus endpoints REST:
  - `GET /api/categorias` — listar todas las categorías.
  - `GET /api/categorias/{idCategoria}` — obtener categoría por ID.
  - `GET /api/categorias/tipo/{categoria}` — filtrar por grupo/tipo de categoría.
  - `POST /api/categorias` — crear categoría.
  - `PUT /api/categorias/{idCategoria}` — actualizar categoría.
  - `DELETE /api/categorias/{idCategoria}` — eliminar categoría, validando que no tenga productos asociados (`409 Conflict`).
-  Agregar pruebas unitarias de servicio y controlador.



### 2. Módulo de Productos (`/api/productos`)
Ya tenemos la entidad `Producto` corregida (`descripcion`, relación `@ManyToOne` con `Categoria`) y `ProductoRepository` (con `findByCategoria_IdCategoria` y `findByNombreContainingIgnoreCase`), pero **nos falta**:
-  Crear los DTOs (`ProductoRequestDTO` y `ProductoResponseDTO`).
-  Agregar consultas auxiliares en el repositorio si las requerimos (por ejemplo, productos con stock disponible o verificar si una categoría tiene productos asociados).
-  Implementar la capa de servicio (`ProductoService` y `ProductoServiceImpl`) validando precio positivo, stock no negativo y existencia de la categoría.
- [ ] Implementar `ProductoController` con sus endpoints REST:
  - `GET /api/productos` — listar catálogo con filtros opcionales (`?categoriaId=`, `?nombre=`, `?disponibles=true`).
  - `GET /api/productos/{idProducto}` — obtener producto por ID.
  - `GET /api/productos/categoria/{categoriaId}` — listar productos por categoría.
  - `POST /api/productos` — crear producto en el catálogo.
  - `PUT /api/productos/{idProducto}` — actualizar un producto existente.
  - `PATCH /api/productos/{idProducto}/stock?stock={cantidad}` — actualizar únicamente el stock.
  - `DELETE /api/productos/{idProducto}` — eliminar producto validando que no esté referenciado en algún `DetallePedido` ( da`409 Conflict`).
-  Agregar pruebas unitarias de servicio y controlador.


### 3. Módulo de Detalles de Pedido (`/api/detalles-pedido`)
Ya tenemos la entidad `DetallePedido` y `DetallePedidoRepository` (`findByPedidoIdPedido` y `findByProductoId`), pero **nos falta**:
-  Crear los DTOs (`DetallePedidoRequestDTO` y `DetallePedidoResponseDTO`).
-  Implementar la capa de servicio (`DetallePedidoService` y `DetallePedidoServiceImpl`) con la lógica crítica de negocio:
  - Calcular automáticamente `precioUnitario` (desde el producto) y `subtotal` (`precioUnitario * cantidad`).
  - **Descontar stock** del producto al agregar un detalle (devolviendo `409 Conflict` si no hay stock suficiente).
  - **Ajustar la diferencia de stock** al modificar la cantidad de un detalle.
  - **Restaurar el stock** al eliminar un detalle.
- [ ] Implementar `DetallePedidoController` con sus endpoints REST:
  - `GET /api/detalles-pedido` — listar detalles.
  - `GET /api/detalles-pedido/{idDetalle}` — obtener detalle por ID.
  - `GET /api/detalles-pedido/pedido/{pedidoId}` — listar los productos/detalles de un pedido.
  - `GET /api/detalles-pedido/producto/{productoId}` — listar detalles donde aparece un producto.
  - `POST /api/detalles-pedido` — agregar producto a un pedido.
  - `PATCH /api/detalles-pedido/{idDetalle}/cantidad?cantidad={nuevaCantidad}` — actualizar cantidad y recalcular subtotal/stock.
  - `DELETE /api/detalles-pedido/{idDetalle}` — eliminar detalle y devolver stock.
-  Agregar pruebas unitarias (especialmente de cálculo de subtotal y control de stock).



### 4. Completar y reforzar el módulo de Usuarios
Actualmente tenemos en `develop` el avance de `UsuarioController` y `UsuarioService` (`GET /ecommerce/usuarios/`, `GET /ecommerce/usuarios/{id}` y `POST /ecommerce/usuarios/`), pero **nos falta**:
-  **Dejar de exponer la contraseña en las respuestas JSON**: hoy `UsuarioController` devuelve directamente la entidad `Usuario` (incluyendo el campo `contrasena`). Necesitamos introducir `UsuarioRequestDTO` y `UsuarioResponseDTO`.
-  **Encriptar las contraseñas** con BCrypt antes de guardarlas en la base de datos (hoy se guardan en texto plano).
- [ ] Implementar los endpoints que faltan del CRUD:
  - `PUT` para actualizar datos del usuario (asegurando que no se pueda escalar `isAdmin` desde la petición).
  - `DELETE` para eliminar un usuario (validando que no tenga pedidos asociados para devolver `409 Conflict`).
-  **Definir una convención uniforme de rutas**: actualmente Usuarios usa `/ecommerce/usuarios/` (con diagonal final obligatoria en `GET` y `POST`) mientras que Pedidos usa `/api/pedidos`. Nos conviene acordar con el frontend si unificamos todo bajo `/api/...` (y si mantenemos `/ecommerce/usuarios` como alias temporal).
-  Revisar la longitud de la columna `contraseña` en `Usuario.java` (`length = 225` frente a `VARCHAR(255)` en `deploy/schema.sql`) y agregar pruebas unitarias (`UsuarioServiceTest`).



### 5. Seguridad, Autenticación y Roles (`Spring Security` + `JWT`)
En `build.gradle`, las dependencias de `spring-boot-starter-security` y `jjwt` siguen comentadas. Para que el frontend pueda iniciar sesión y proteger rutas administrativas, **nos falta**:
-  Activar `spring-boot-starter-security` y `jjwt` en `build.gradle`.
-  Implementar la infraestructura JWT (`JwtService`, `JwtAuthenticationFilter` y `AuthenticatedUser`) y `PasswordEncoder` (`BCryptPasswordEncoder`).
-  Configurar `SecurityConfig` (sesión stateless, rutas públicas del catálogo y login/registro, rutas protegidas para usuarios autenticados y rutas exclusivas para `isAdmin = true`).
- [ ] Implementar los endpoints de autenticación (`AuthController` + `AuthService` + `LoginRequestDTO` + `AuthResponseDTO`):
  - `POST /api/auth/register` — registrar usuario (`isAdmin = false`), encriptar contraseña y devolver JWT + datos del usuario.
  - `POST /api/auth/login` — validar credenciales y devolver JWT + datos del usuario (incluyendo `isAdmin` para el panel de admin del frontend).
  - `GET /api/auth/me` — devolver datos del usuario autenticado para restaurar sesión en el frontend.
-  Proteger el acceso a datos ajenos (por ejemplo, que un usuario normal solo pueda consultar/editar su propio perfil y sus propios pedidos, salvo que sea admin).
-  Agregar las variables `JWT_SECRET` y `JWT_EXPIRATION_MS` en `application.properties`, `application-prod.properties` y `.github/workflows/deploy-master.yml`.



### 6. CORS, Manejo global de errores y Chequeos de salud del servicio
Para no atorarnos en problemas al conectar el frontend y al monitorear el servidor en producción, **nos falta**:
-  **Configurar CORS** (`CORS_ALLOWED_ORIGINS`): sin esto, el navegador bloqueará las peticiones del frontend al backend cuando corran en distinto dominio o puerto.
-  **Manejo global de excepciones** (`GlobalExceptionHandler` + `ApiErrorResponse`): para estandarizar todas las respuestas de error (`400`, `401`, `403`, `404`, `405`, `409`) en un mismo formato JSON legible por el frontend.
-  **Endpoint de salud** (`GET /api/health` en `HealthController`): útil para comprobar rápidamente que el servicio levantó bien después de un despliegue.



### 7. Pruebas de integración de punto a punto y documentación final (para presentación estaría bien).
-  Agregar pruebas de integración del flujo completo de compra (`Categoría -> Producto -> Usuario -> Pedido -> DetallePedido -> control de stock -> eliminaciones`).
-  Agregar pruebas de integración de autenticación, roles y permisos (`401` sin token, `403` sin rol admin, acceso propio vs ajeno).
-  Actualizar `README.md` y `deploy/endpoints.md` conforme cada integrante vaya subiendo sus endpoints a `develop`.
-  (Opcional) Parametrizar `application.properties` local con variables de entorno y agregar `spring.jpa.open-in-view=false` cuando hagamos el cierre de configuración.

---
---
---
---


## Orden sugerido para integrarlo como equipo

1. **Unificar contratos y rutas** con el frontend (`/api/...`, nombres de campos JSON y códigos de estado).
2. **Completar los módulos de catálogo y compra** por cada responsable: `Categoría`, `Producto`, `DetallePedido` y completar `Usuario` (DTOs + `PUT`/`DELETE`).
3. **Integrar CORS y manejo global de errores** para desbloquear pruebas reales con el frontend.
4. **Activar Seguridad (BCrypt + JWT + roles `isAdmin`)** y los endpoints de `/api/auth`.
5. **Correr pruebas de integración completas** y actualizar el workflow de despliegue con las variables finales antes de pasar a `master`.
