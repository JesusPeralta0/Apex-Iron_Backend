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

## Módulos pendientes por definir por el equipo

Las entidades y repositorios base ya se encuentran integrados, pero sus servicios, DTOs y endpoints REST quedan pendientes de definir por los responsables correspondientes:

- **Categorías**: pendiente definir servicio, DTOs y endpoints REST (`Categoria` y `CategoriaRepository` integrados).
- **Productos**: pendiente definir servicio, DTOs y endpoints REST (`Producto` y `ProductoRepository` integrados).
- **Detalles de pedido**: pendiente definir servicio, DTOs y endpoints REST (`DetallePedido` y `DetallePedidoRepository` integrados).
- **Autenticación / Seguridad (JWT)**: pendiente definir por el equipo (`spring-boot-starter-security` y `jjwt` permanecen comentados en `build.gradle`).
- **Endpoints adicionales de Usuarios (`PUT`, `DELETE`, etc.)**: pendientes por definir por el equipo responsable de `Usuario`.
