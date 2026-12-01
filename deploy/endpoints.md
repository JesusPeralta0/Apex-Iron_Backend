# Endpoints disponibles

> Este documento refleja únicamente los endpoints implementados actualmente en `develop`. Los módulos faltantes quedan pendientes de definición e implementación por parte de sus respectivos responsables en el equipo.

---

## Usuarios (`/api/usuarios`)

Definidos en `UsuarioController`. Las respuestas utilizan `UsuarioResponseDTO` (no exponen la contraseña).

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/usuarios` | Obtiene la lista de todos los usuarios. |
| `GET` | `/api/usuarios/{id}` | Obtiene un usuario por su ID (`404 Not Found` si no existe). |
| `POST` | `/api/usuarios` | Registra un nuevo usuario (`isAdmin = false` por defecto, correo único normalizado a minúsculas, teléfono de 10 dígitos y contraseña de al menos 8 caracteres con letras y números). |
| `PUT` | `/api/usuarios/{id}` | Actualiza los datos de un usuario existente usando `UsuarioUpdateRequestDTO` (`contrasena` opcional; si se omite o va vacía se conserva la actual). |
| `DELETE` | `/api/usuarios/{id}` | Elimina un usuario (`409 Conflict` si tiene pedidos asociados). |

Ejemplo de body (`POST`):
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

Ejemplo de body (`PUT`, con contraseña opcional):
```json
{
  "nombre": "Carlos",
  "apellido": "Estrada",
  "correo": "carlos@apexiron.com",
  "telefono": "5598765432",
  "direccion": "Av. Insurgentes 250"
}
```

---

## Pedidos (`/api/pedidos`)

Definidos en `PedidoController`.

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/pedidos` | Lista todos los pedidos. |
| `GET` | `/api/pedidos/{idPedido}` | Obtiene un pedido por su ID. |
| `GET` | `/api/pedidos/usuario/{usuarioId}` | Lista los pedidos de un usuario específico. |
| `GET` | `/api/pedidos/estado/{estado}` | Filtra pedidos por estado (ej. `PENDIENTE`, `PAGADO`, `ENVIADO`). |
| `GET` | `/api/pedidos/fecha/{YYYY-MM-DD}` | Filtra pedidos por fecha exacta. |
| `POST` | `/api/pedidos` | Crea un pedido nuevo (si `fechaPedido` se omite, asigna la fecha actual). |
| `PUT` | `/api/pedidos/{idPedido}` | Actualiza fecha, estado y usuario de un pedido. |
| `PATCH` | `/api/pedidos/{idPedido}/estado?estado={nuevoEstado}` | Cambia únicamente el estado del pedido. |
| `DELETE` | `/api/pedidos/{idPedido}` | Elimina un pedido (`409 Conflict` si tiene detalles asociados). |

Ejemplo de body (`POST` / `PUT`):
```json
{
  "fechaPedido": "2026-11-30",
  "estado": "PENDIENTE",
  "usuarioId": 1
}
```

---

## Detalles de Pedido (`/api/detalles-pedido`)

Definidos en `DetallePedidoController`.

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/detalles-pedido` | Lista todos los detalles de pedido registrados. |
| `GET` | `/api/detalles-pedido/{id}` | Obtiene un detalle de pedido por su ID (`404 Not Found` si no existe). |
| `GET` | `/api/detalles-pedido/pedido/{idPedido}` | Lista los detalles asociados a un pedido específico. |
| `GET` | `/api/detalles-pedido/producto/{idProducto}` | Lista los detalles en los que aparece un producto específico. |
| `POST` | `/api/detalles-pedido` | Agrega un producto a un pedido, calcula `precioUnitario` y `subtotal` automáticamente y descuenta el `stock` (`409 Conflict` si no hay stock suficiente). |
| `PATCH` | `/api/detalles-pedido/{id}/cantidad?cantidad={nuevaCantidad}` | Actualiza la cantidad del detalle, recalcula el `subtotal` y ajusta la diferencia de `stock` (`409 Conflict` si no hay inventario para el aumento). |
| `DELETE` | `/api/detalles-pedido/{id}` | Elimina un detalle de pedido y restaura las unidades al `stock` del producto. |

Ejemplo de body (`POST`):
```json
{
  "idPedido": 1,
  "idProducto": 3,
  "cantidad": 2
}
```

---

## Productos (`/api/productos`)

Definidos en `ProductoController`.

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/productos` | Lista productos con filtros opcionales por query params: `?categoriaId={id}`, `?nombre={texto}`, `?disponibles={true\|false}`. |
| `GET` | `/api/productos/{idProducto}` | Obtiene un producto por su ID (`404 Not Found` si no existe). |
| `GET` | `/api/productos/categoria/{categoriaId}` | Lista los productos pertenecientes a una categoría (`404 Not Found` si la categoría no existe). |
| `POST` | `/api/productos` | Crea un nuevo producto validando nombre, descripción, precio, stock y categoría existente. |
| `PUT` | `/api/productos/{idProducto}` | Actualiza los datos de un producto existente. |
| `PATCH` | `/api/productos/{idProducto}/stock?stock={nuevoStock}` | Actualiza únicamente el stock de un producto (no negativo). |
| `DELETE` | `/api/productos/{idProducto}` | Elimina un producto (`409 Conflict` si tiene detalles de pedido asociados). |

Ejemplo de body (`POST` / `PUT`):
```json
{
  "nombre": "Whey Protein 2kg",
  "descripcion": "Proteina aislada de suero sabor chocolate",
  "precio": 1299.50,
  "stock": 25,
  "categoriaId": 1
}
```

---

## Categorías (`/api/categorias`)

Definidos en `CategoriaController`.

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/categorias` | Lista todas las categorías registradas. |
| `GET` | `/api/categorias/{idCategoria}` | Obtiene una categoría por su ID (`404 Not Found` si no existe). |
| `GET` | `/api/categorias/tipo/{categoria}` | Filtra categorías por su grupo/tipo (`categoria`). |
| `POST` | `/api/categorias` | Crea una nueva categoría validando campos obligatorios y longitudes máximas (`80` y `45`). |
| `PUT` | `/api/categorias/{idCategoria}` | Actualiza los datos de una categoría existente. |
| `DELETE` | `/api/categorias/{idCategoria}` | Elimina una categoría (`409 Conflict` si tiene productos asociados). |

Ejemplo de body (`POST` / `PUT`):
```json
{
  "categoria": "Equipamiento",
  "nombre": "Pesas",
  "descripcion": "Mancuernas, discos y barras olímpicas"
}
```

---

## Chequeo de salud (`/api/health`)

Definido en `HealthController`. Permite verificar si la API está activa desde monitoreo o el frontend.

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/health` | Devuelve `200 OK` con `status: "UP"`, nombre del servicio y `timestamp`. |

---

## Formato estándar de errores (`GlobalExceptionHandler`)

Todas las respuestas de error (`400`, `404`, `405`, `409`, `500`) se devuelven en JSON con `ApiErrorResponse`:

```json
{
  "timestamp": "2026-12-01T19:20:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Error de validación en los datos enviados.",
  "path": "/api/usuarios",
  "errors": {
    "correo": "Correo inválido"
  }
}
```

*(El objeto `errors` solo se incluye cuando existen errores de validación por campo).*

---

## Módulos pendientes por definir por el equipo

Los 5 módulos core (`Usuario`, `Categoria`, `Producto`, `Pedido` y `DetallePedido`), así como CORS, el manejo global de errores y `/api/health`, ya están implementados y probados. Queda pendiente:

- **Autenticación / Seguridad (JWT + BCrypt)**: activar `spring-boot-starter-security` y `jjwt`, encriptar contraseñas, implementar `/api/auth/register`, `/api/auth/login` y `/api/auth/me`, y proteger rutas por rol (`isAdmin` únicamente modificable vía SQL directo en MySQL, nunca por endpoint).
