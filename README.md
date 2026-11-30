# Apex Iron Backend

## Requisitos

- JDK 21+
- MySQL 8+ (para entorno local/producción; las pruebas usan H2 en memoria automáticamente)

## Configuración de base de datos

1. Crear la base de datos en MySQL con codificación `utf8mb4` (por la columna `contraseña`):
   ```sql
   CREATE DATABASE IF NOT EXISTS apexiron
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;
   ```

2. Ajusta las credenciales locales en `src/main/resources/application.properties` (o mediante variables de entorno en el perfil `prod` con `src/main/resources/application-prod.properties`).

## Compilación, pruebas y ejecución

```bash
# Ejecutar suite de pruebas (JUnit 5 + H2)
./gradlew test

# Construir JAR ejecutable
./gradlew bootJar

# Ejecutar aplicación (local)
./gradlew bootRun
```

## Endpoints implementados actualmente

Consulta la referencia en [`deploy/endpoints.md`](deploy/endpoints.md).

### Usuarios (`/ecommerce/usuarios`)
- `GET /ecommerce/usuarios/` — Listar usuarios
- `GET /ecommerce/usuarios/{id}` — Obtener usuario por ID
- `POST /ecommerce/usuarios/` — Registrar usuario

### Pedidos (`/api/pedidos`)
- `GET /api/pedidos` — Listar pedidos
- `GET /api/pedidos/{idPedido}` — Obtener pedido por ID
- `GET /api/pedidos/usuario/{usuarioId}` — Pedidos por usuario
- `GET /api/pedidos/estado/{estado}` — Pedidos por estado
- `GET /api/pedidos/fecha/{YYYY-MM-DD}` — Pedidos por fecha
- `POST /api/pedidos` — Crear pedido
- `PUT /api/pedidos/{idPedido}` — Actualizar pedido
- `PATCH /api/pedidos/{idPedido}/estado?estado={nuevoEstado}` — Actualizar estado
- `DELETE /api/pedidos/{idPedido}` — Eliminar pedido (`409` si tiene detalles asociados)

## Módulos pendientes por el equipo

Los endpoints REST, servicios y DTOs de **Categorías**, **Productos**, **Detalles de pedido**, **Autenticación/Seguridad** y operaciones adicionales de **Usuarios** quedan pendientes de definir por los compañeros responsables de cada módulo.
