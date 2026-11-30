# Ajustes al diagrama Entidad-Relación (ER)

Hola equipo. Al momento de juntar las ramas de todos (`feature/categoria-producto`, `feature/detalle` y lo ya integrado en `develop`, incluyendo `Feature/productov2` #8) y revisar el diagrama ER original contra el código de JPA y el `schema.sql`, salieron varios detallitos que conviene dejar anotados aquí para que todos estemos en la misma página.

---

## 1. La columna `detalle_id_detalle` en `PRODUCTO`

En el diagrama original aparecía `detalle_id_detalle` dentro de la tabla `PRODUCTO` (y además marcada como PK). Ese fue un error de modelado que ya quedó corregido en `develop` (PR #8 `Feature/productov2`): la llave foránea hacia producto vive en `detalle_pedido` (`id_producto`), no al revés.

---

## 2. `categoria_id_categoria` como FK en `PRODUCTO`

En el código de `develop` (PR #8) y en `deploy/schema.sql`:
- `id_producto` es la **única llave primaria (PK)**.
- `categoria_id_categoria` es únicamente **llave foránea (FK)** apuntando a `categoria(id_categoria)`.

### Nota sobre `categoria_id_categoria` vs `id_categoria`
En `feature/categoria-producto` venía como `id_categoria` y en `develop` (PR #8) quedó como `categoria_id_categoria`. Se conserva `categoria_id_categoria` tal como se aprobó en `develop`, manteniendo la misma convención que `Pedido` (`usuario_id_usuario`).

---

## 3. Cambios en `DETALLE` -> `detalle_pedido`

Se integró la entidad `DetallePedido` y `DetallePedidoRepository` de `feature/detalle`:
- llave primaria simple autoincremental `id_detalle`
- llaves foráneas `id_pedido` e `id_producto`
- columnas `cantidad`, `precio_unitario` y `subtotal`

---

## 4. Relación `@OneToMany` en `Categoria`

Se integró la relación `@OneToMany(mappedBy = "categoria", cascade = CascadeType.ALL)` de `feature/categoria-producto` en `Categoria.java`, agregando `@JsonIgnore` para evitar ciclos infinitos al serializar JSON.

---

## Cómo quedaron las 5 tablas

- **`usuario`**: `id_usuario` (PK), `nombre`, `apellido`, `correo` (UNIQUE), `contraseña`, `telefono`, `direccion`, `is_admin`.
- **`categoria`**: `id_categoria` (PK), `categoria`, `nombre`, `descripcion`.
- **`producto`**: `id_producto` (PK), `nombre`, `descripcion`, `precio`, `stock`, `categoria_id_categoria` (FK -> `categoria`).
- **`pedido`**: `id_pedido` (PK), `fecha_pedido`, `estado`, `usuario_id_usuario` (FK -> `usuario`).
- **`detalle_pedido`**: `id_detalle` (PK), `id_pedido` (FK -> `pedido`), `id_producto` (FK -> `producto`), `cantidad`, `precio_unitario`, `subtotal`.
