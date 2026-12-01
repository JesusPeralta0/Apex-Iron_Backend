# Endpoints disponibles — Apex-Iron Backend

> Contrato completo de la API REST del backend para consumo desde el frontend y pruebas en Postman / Bruno.
> Todos los módulos core (`Auth`, `Usuarios`, `Categorías`, `Productos`, `Pedidos`, `Detalles de Pedido`, `Health`) junto con **CORS**, **manejo global de errores** y **seguridad JWT + BCrypt** están implementados y probados.

## Convenciones para el Frontend

- **Base URL local:** `http://localhost:8080`
- **Content-Type:** `application/json` en peticiones con body (`POST`, `PUT`).
- **Autenticación:** enviar `Authorization: Bearer <token>` en todas las rutas marcadas como **Autenticado** o **Admin**.
- **Fechas:** formato ISO `YYYY-MM-DD` (ejemplo: `"2026-12-01"`).
- **Roles (`isAdmin`):** `isAdmin` **nunca** se envía ni se modifica por API (siempre se crea como `false`). Para promover un administrador debe hacerse por SQL directo en MySQL:
  ```sql
  UPDATE usuario SET is_admin = 1 WHERE correo = 'admin@apexiron.com';
  ```
- **CORS:** orígenes permitidos configurables mediante `CORS_ALLOWED_ORIGINS` (en local permite `localhost:5173`, `localhost:5500`, `127.0.0.1:5500` y `localhost:3000`).

---

## 1. Chequeo de salud (`/api/health`)

Definido en `HealthController`.

| Método | Ruta | Acceso | Códigos HTTP | Descripción |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Público | `200` | Verifica que el servidor esté activo. |

Ejemplo de respuesta (`200 OK`):
```json
{
  "status": "UP",
  "service": "apexiron-backend",
  "timestamp": "2026-12-01T19:20:00Z"
}
```

---

## 2. Autenticación (`/api/auth`)

Definidos en `AuthController`. Usa sesiones sin estado (`STATELESS`) con JWT y contraseñas cifradas con `BCrypt`.

| Método | Ruta | Acceso | Códigos HTTP | Descripción |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Público | `201`, `400`, `409` | Registra un cliente nuevo (`isAdmin = false`), cifra la contraseña con BCrypt y devuelve JWT + datos públicos del usuario. |
| `POST` | `/api/auth/login` | Público | `200`, `400`, `401` | Valida `correo` y `contrasena` con BCrypt y devuelve JWT + datos públicos del usuario. |
| `GET` | `/api/auth/me` | Autenticado | `200`, `401`, `404` | Devuelve los datos actualizados desde BD del usuario autenticado (ideal para restaurar sesión en el frontend). |

Ejemplo de body (`POST /api/auth/register`):
```json
{
  "nombre": "Carlos",
  "apellido": "Estrada",
  "correo": "carlos@apexiron.com",
  "contrasena": "ApexIron2026!",
  "telefono": "5512345678",
  "direccion": "Av. Reforma 100"
}
```

Ejemplo de body (`POST /api/auth/login`):
```json
{
  "correo": "carlos@apexiron.com",
  "contrasena": "ApexIron2026!"
}
```

Ejemplo de respuesta (`POST /api/auth/register` -> `201`, `POST /api/auth/login` -> `200`):
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInMs": 86400000,
  "usuario": {
    "id": 1,
    "nombre": "Carlos",
    "apellido": "Estrada",
    "correo": "carlos@apexiron.com",
    "telefono": "5512345678",
    "direccion": "Av. Reforma 100",
    "isAdmin": false
  }
}
```

Ejemplo de respuesta (`GET /api/auth/me` -> `200`):
```json
{
  "id": 1,
  "nombre": "Carlos",
  "apellido": "Estrada",
  "correo": "carlos@apexiron.com",
  "telefono": "5512345678",
  "direccion": "Av. Reforma 100",
  "isAdmin": false
}
```

---

## 3. Categorías (`/api/categorias`)

Definidos en `CategoriaController`. Lectura pública para el catálogo; escritura exclusiva para administradores.

| Método | Ruta | Acceso | Códigos HTTP | Descripción |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/categorias` | Público | `200` | Lista todas las categorías registradas. |
| `GET` | `/api/categorias/{idCategoria}` | Público | `200`, `400`, `404` | Obtiene una categoría por su ID. |
| `GET` | `/api/categorias/tipo/{categoria}` | Público | `200`, `400` | Filtra categorías por su grupo/tipo (`categoria`). |
| `POST` | `/api/categorias` | Admin | `201`, `400`, `401`, `403` | Crea una categoría (`categoria` máx. 80, `nombre` máx. 45, `descripcion` obligatoria). |
| `PUT` | `/api/categorias/{idCategoria}` | Admin | `200`, `400`, `401`, `403`, `404` | Actualiza una categoría existente. |
| `DELETE` | `/api/categorias/{idCategoria}` | Admin | `204`, `400`, `401`, `403`, `404`, `409` | Elimina una categoría (`409` si tiene productos asociados). |

Ejemplo de body (`POST` / `PUT`):
```json
{
  "categoria": "Equipamiento",
  "nombre": "Pesas",
  "descripcion": "Mancuernas, discos y barras olímpicas"
}
```

Ejemplo de respuesta (`CategoriaResponseDTO`):
```json
{
  "idCategoria": 1,
  "categoria": "Equipamiento",
  "nombre": "Pesas",
  "descripcion": "Mancuernas, discos y barras olímpicas"
}
```

---

## 4. Productos (`/api/productos`)

Definidos en `ProductoController`. Lectura pública para el catálogo y búsqueda; gestión exclusiva para administradores.

| Método | Ruta | Acceso | Códigos HTTP | Descripción |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/productos` | Público | `200`, `400` | Lista productos con filtros opcionales combinables: `?categoriaId={id}`, `?nombre={texto}`, `?disponibles={true\|false}`. |
| `GET` | `/api/productos/{idProducto}` | Público | `200`, `400`, `404` | Obtiene el detalle de un producto por su ID. |
| `GET` | `/api/productos/categoria/{categoriaId}` | Público | `200`, `400`, `404` | Lista los productos pertenecientes a una categoría existente. |
| `POST` | `/api/productos` | Admin | `201`, `400`, `401`, `403`, `404` | Crea un producto (`nombre` máx. 45, `precio > 0`, `stock >= 0`, `categoriaId` existente). |
| `PUT` | `/api/productos/{idProducto}` | Admin | `200`, `400`, `401`, `403`, `404` | Actualiza todos los datos de un producto existente. |
| `PATCH` | `/api/productos/{idProducto}/stock?stock={nuevoStock}` | Admin | `200`, `400`, `401`, `403`, `404` | Actualiza únicamente el `stock` del producto (`>= 0`). |
| `DELETE` | `/api/productos/{idProducto}` | Admin | `204`, `400`, `401`, `403`, `404`, `409` | Elimina un producto (`409` si tiene detalles de pedido asociados). |

Ejemplo de body (`POST` / `PUT`):
```json
{
  "nombre": "Whey Protein 2kg",
  "descripcion": "Proteína aislada de suero sabor chocolate",
  "precio": 1299.50,
  "stock": 25,
  "categoriaId": 1
}
```

Ejemplo de respuesta (`ProductoResponseDTO`):
```json
{
  "idProducto": 1,
  "nombre": "Whey Protein 2kg",
  "descripcion": "Proteína aislada de suero sabor chocolate",
  "precio": 1299.50,
  "stock": 25,
  "categoriaId": 1,
  "categoriaNombre": "Proteínas"
}
```

---

## 5. Usuarios (`/api/usuarios`)

Definidos en `UsuarioController`. Nunca exponen la contraseña en las respuestas (`UsuarioResponseDTO`). Para registro público desde el frontend usar `POST /api/auth/register`.

| Método | Ruta | Acceso | Códigos HTTP | Descripción |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/usuarios` | Admin | `200`, `401`, `403` | Obtiene la lista completa de usuarios registrados. |
| `GET` | `/api/usuarios/{id}` | Autenticado (propio o Admin) | `200`, `400`, `401`, `403`, `404` | Obtiene los datos públicos de un usuario por su ID. |
| `POST` | `/api/usuarios` | Admin | `201`, `400`, `401`, `403`, `409` | Alta administrativa de usuario (`isAdmin = false` siempre, contraseña cifrada con BCrypt). |
| `PUT` | `/api/usuarios/{id}` | Autenticado (propio o Admin) | `200`, `400`, `401`, `403`, `404`, `409` | Actualiza perfil con `UsuarioUpdateRequestDTO` (`contrasena` opcional; si se omite o va vacía se conserva la actual; nunca cambia `isAdmin`). |
| `DELETE` | `/api/usuarios/{id}` | Autenticado (propio o Admin) | `204`, `400`, `401`, `403`, `404`, `409` | Elimina un usuario (`409` si tiene pedidos asociados). |

Reglas de validación de campos:
- `nombre` / `apellido`: obligatorios, máx. 45 caracteres.
- `correo`: obligatorio, formato válido, único (normalizado a minúsculas), máx. 100 caracteres.
- `contrasena`: obligatoria en `POST` / `register`, **opcional** en `PUT`; mínimo 8 y máximo 255 caracteres, debe incluir letras y números, admite símbolos especiales, sin espacios.
- `telefono`: obligatorio, exactamente 10 dígitos numéricos.
- `direccion`: obligatoria, máx. 150 caracteres.

Ejemplo de body (`PUT /api/usuarios/{id}`, sin cambiar contraseña):
```json
{
  "nombre": "Carlos",
  "apellido": "Estrada",
  "correo": "carlos@apexiron.com",
  "telefono": "5598765432",
  "direccion": "Av. Insurgentes 250"
}
```

Ejemplo de respuesta (`UsuarioResponseDTO`):
```json
{
  "id": 1,
  "nombre": "Carlos",
  "apellido": "Estrada",
  "correo": "carlos@apexiron.com",
  "telefono": "5598765432",
  "direccion": "Av. Insurgentes 250",
  "isAdmin": false
}
```

---

## 6. Pedidos (`/api/pedidos`)

Definidos en `PedidoController`. Los clientes crean y consultan únicamente sus propios pedidos; los administradores consultan todos y gestionan cambios de estado.

| Método | Ruta | Acceso | Códigos HTTP | Descripción |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/pedidos` | Admin | `200`, `401`, `403` | Lista todos los pedidos del sistema. |
| `GET` | `/api/pedidos/{idPedido}` | Autenticado (propio o Admin) | `200`, `400`, `401`, `403`, `404` | Obtiene un pedido por su ID. |
| `GET` | `/api/pedidos/usuario/{usuarioId}` | Autenticado (propio o Admin) | `200`, `400`, `401`, `403` | Lista los pedidos de un usuario específico (historial de compras). |
| `GET` | `/api/pedidos/estado/{estado}` | Admin | `200`, `400`, `401`, `403` | Filtra pedidos por estado (ej. `PENDIENTE`, `PAGADO`, `ENVIADO`). |
| `GET` | `/api/pedidos/fecha/{YYYY-MM-DD}` | Admin | `200`, `400`, `401`, `403` | Filtra pedidos por fecha exacta. |
| `POST` | `/api/pedidos` | Autenticado (propio `usuarioId` o Admin) | `201`, `400`, `401`, `403`, `404` | Crea un pedido nuevo (si `fechaPedido` se omite, asigna la fecha actual). |
| `PUT` | `/api/pedidos/{idPedido}` | Admin | `200`, `400`, `401`, `403`, `404` | Actualiza fecha, estado y usuario de un pedido. |
| `PATCH` | `/api/pedidos/{idPedido}/estado?estado={nuevoEstado}` | Admin | `200`, `400`, `401`, `403`, `404` | Cambia únicamente el estado del pedido (máx. 45 caracteres). |
| `DELETE` | `/api/pedidos/{idPedido}` | Admin | `204`, `400`, `401`, `403`, `404`, `409` | Elimina un pedido (`409` si tiene detalles asociados). |

Ejemplo de body (`POST` / `PUT`):
```json
{
  "fechaPedido": "2026-12-01",
  "estado": "PENDIENTE",
  "usuarioId": 1
}
```

Ejemplo de respuesta (`PedidoResponseDTO`):
```json
{
  "idPedido": 10,
  "fechaPedido": "2026-12-01",
  "estado": "PENDIENTE",
  "usuarioId": 1
}
```

---

## 7. Detalles de Pedido (`/api/detalles-pedido`)

Definidos en `DetallePedidoController`. El servidor toma el `precioUnitario` real del catálogo, calcula el `subtotal` y descuenta/restaura el `stock` automáticamente.

| Método | Ruta | Acceso | Códigos HTTP | Descripción |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/detalles-pedido` | Admin | `200`, `401`, `403` | Lista todos los detalles de pedido registrados. |
| `GET` | `/api/detalles-pedido/{id}` | Autenticado (propio o Admin) | `200`, `400`, `401`, `403`, `404` | Obtiene un detalle de pedido por su ID. |
| `GET` | `/api/detalles-pedido/pedido/{idPedido}` | Autenticado (propio o Admin) | `200`, `400`, `401`, `403`, `404` | Lista los productos incluidos en un pedido específico. |
| `GET` | `/api/detalles-pedido/producto/{idProducto}` | Admin | `200`, `400`, `401`, `403` | Lista los detalles en los que aparece un producto específico. |
| `POST` | `/api/detalles-pedido` | Autenticado (propio o Admin) | `201`, `400`, `401`, `403`, `404`, `409` | Agrega un producto al pedido, calcula `precioUnitario` y `subtotal`, y descuenta `stock` (`409` si no hay stock suficiente). |
| `PATCH` | `/api/detalles-pedido/{id}/cantidad?cantidad={nuevaCantidad}` | Autenticado (propio o Admin) | `200`, `400`, `401`, `403`, `404`, `409` | Ajusta cantidad, recalcula `subtotal` y actualiza la diferencia en `stock` (`409` si no hay stock para el aumento). |
| `DELETE` | `/api/detalles-pedido/{id}` | Autenticado (propio o Admin) | `204`, `400`, `401`, `403`, `404` | Elimina el detalle del pedido y restaura las unidades al `stock` del producto. |

Ejemplo de body (`POST`):
```json
{
  "idPedido": 10,
  "idProducto": 3,
  "cantidad": 2
}
```

Ejemplo de respuesta (`DetallePedidoResponseDTO`):
```json
{
  "idDetalle": 25,
  "idPedido": 10,
  "idProducto": 3,
  "nombreProducto": "Whey Protein 2kg",
  "cantidad": 2,
  "precioUnitario": 1299.50,
  "subtotal": 2599.00
}
```

---

## 8. Formato estándar de errores (`GlobalExceptionHandler` y `SecurityConfig`)

Todas las respuestas de error (`400`, `401`, `403`, `404`, `405`, `409`, `500`) se devuelven en JSON con `ApiErrorResponse`:

```json
{
  "timestamp": "2026-12-01T19:20:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Error de validación en los datos enviados.",
  "path": "/api/auth/register",
  "errors": {
    "correo": "Correo inválido",
    "telefono": "El teléfono debe contener exactamente 10 dígitos"
  }
}
```

*(El objeto `errors` solo se incluye cuando existen errores de validación por campo).*
