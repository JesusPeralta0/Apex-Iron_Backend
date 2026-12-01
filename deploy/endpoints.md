# Endpoints disponibles

> Este documento refleja únicamente los endpoints implementados actualmente en `develop`. Los módulos faltantes quedan pendientes de definición e implementación por parte de sus respectivos responsables en el equipo.

---

## Usuarios (`/ecommerce/usuarios`)

Definidos en `UsuarioController` (PR #7 en `develop`).

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/ecommerce/usuarios/` | Obtiene la lista de todos los usuarios. |
| `GET` | `/ecommerce/usuarios/{id}` | Obtiene un usuario por su ID. |
| `POST` | `/ecommerce/usuarios/` | Registra un nuevo usuario (`isAdmin = false` por defecto). |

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

## Módulos pendientes por definir por el equipo

Las entidades y repositorios base ya se encuentran integrados, pero sus servicios, DTOs y endpoints REST quedan pendientes de definir por los responsables correspondientes:

- **Autenticación / Seguridad (JWT)**: pendiente definir por el equipo (`spring-boot-starter-security` y `jjwt` permanecen comentados en `build.gradle`).
- **Endpoints adicionales de Usuarios (`PUT`, `DELETE`, DTOs, etc.)**: pendientes por integrar/corregir desde `feat/usuarios-endpoints`.
