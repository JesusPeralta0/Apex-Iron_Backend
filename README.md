# Apex Iron. Backend

API REST de Apex Iron desarrollada por el equipo Binary Minds utilizando Spring Boot, Spring Data JPA, Spring Security (JWT + BCrypt) y MySQL.

## Requisitos

- JDK 21+
- MySQL 8+ para ejecución local y producción (las pruebas automatizadas usan H2 en memoria)

## Configuración de base de datos local

1. Crear la base de datos `apexiron_db` con codificación `utf8mb4` (necesaria por la columna `contraseña` en `usuario`):

```sql
CREATE DATABASE IF NOT EXISTS apexiron_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

2. Cargar el esquema de tablas en `deploy/schema.sql` (en MySQL Workbench basta abrir y ejecutar el script completo; desde terminal usa `--default-character-set=utf8mb4` para preservar la `ñ` en `` `contraseña` ``):

```bash
mysql --default-character-set=utf8mb4 -u root -p < deploy/schema.sql
```

3. Verificar las credenciales locales en `src/main/resources/application.properties` (sin commitear contraseñas personales).

## Compilación, pruebas y ejecución

```bash
# Ejecutar suite de pruebas (JUnit 5 + H2)
./gradlew test

# Construir JAR ejecutable
./gradlew bootJar

# Ejecutar aplicación en local (http://localhost:8080)
./gradlew bootRun
```

## Módulos y endpoints principales

La API usa sesiones sin estado (`STATELESS`) con tokens `Authorization: Bearer <token>`, contraseñas cifradas con BCrypt, CORS configurable y respuestas de error estandarizadas en JSON (`ApiErrorResponse`).

- **Salud:** `GET /api/health` (público)
- **Autenticación (`/api/auth`):** `POST /register`, `POST /login`, `POST /forgot-password`, `POST /reset-password` (públicos) y `GET /me` (autenticado)
- **Categorías (`/api/categorias`):** `GET` públicos; `POST`, `PUT`, `DELETE` exclusivos para administradores
- **Productos (`/api/productos`):** `GET` públicos (con filtros `?categoriaId=`, `?nombre=` o `?q=` por nombre/marca/modelo, `?disponibles=`); `POST`, `POST /imagenes` (`multipart/form-data`), `PUT`, `PUT /{id}/imagenes`, `PATCH /{id}/stock`, `DELETE` exclusivos para administradores. Las imágenes subidas se sirven públicamente en `GET /uploads/**`.
- **Reseñas (`/api/productos/{id}/resenas`):** `GET` público; `POST` para cualquier usuario autenticado (recalcula el promedio `calificacion` del producto); `DELETE /{idResena}` para el autor o administrador
- **Usuarios (`/api/usuarios`):** `GET` (lista) y `POST` solo administradores; `GET /{id}`, `PUT /{id}` (contraseña opcional) y `DELETE /{id}` para el propietario o administrador
- **Pedidos (`/api/pedidos`):** `POST /checkout` (atómico: crea pedido, detalles y descuenta stock en una sola transacción), `POST`, `GET /{id}` y `GET /usuario/{usuarioId}` (incluyen `total` calculado y campos opcionales de envío/pago) para el propietario o administrador; listados globales, filtros por estado/fecha, `PUT`, `PATCH /{id}/estado` y `DELETE` solo administradores
- **Detalles de pedido (`/api/detalles-pedido`):** `POST`, `GET /{id}`, `GET /pedido/{idPedido}`, `PATCH /{id}/cantidad` y `DELETE /{id}` (con cálculo automático de subtotal y control de stock) para el propietario o administrador; consultas globales solo administradores

Nota sobre administradores: ningún endpoint permite asignar o modificar `is_admin`. Para promover un usuario administrador debe ejecutarse directamente en MySQL:

```sql
UPDATE usuario SET is_admin = 1 WHERE correo = 'admin@apexiron.com';
```

## Variables de entorno (producción)

El perfil `prod` (`src/main/resources/application-prod.properties`) y el workflow `.github/workflows/deploy-master.yml` utilizan:

- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET` (mínimo 32 caracteres) y `JWT_EXPIRATION_MS` (default `86400000`)
- `CORS_ALLOWED_ORIGINS` (orígenes del frontend separados por comas, sin `/` al final)
- `SERVER_PORT` (default `8080`) y `SPRING_JPA_HIBERNATE_DDL_AUTO` (default `validate`)
- `APP_UPLOADS_DIR` (directorio persistente para imágenes subidas de productos; default `/opt/apexiron/uploads` en `prod` y `uploads` en local)
- `RESEND_API_KEY` y `MAIL_FROM` (envío de códigos de recuperación vía API HTTPS de Resend; si `RESEND_API_KEY` está vacía en local, el código se imprime en consola)
- `PASSWORD_RESET_EXPIRATION_MINUTES` (default `15`) y `PASSWORD_RESET_COOLDOWN_SECONDS` (default `60`)

## Directorios de apoyo

Además del código fuente en `src/` y el wrapper de Gradle (`gradle/`), el repositorio incluye directorios auxiliares para despliegue, automatización y documentación:

- **`deploy/`** — Recursos de base de datos y despliegue en servidor:
  - [`deploy/schema.sql`](./deploy/schema.sql): esquema DDL completo de MySQL con las 8 tablas (`usuario`, `password_reset_token`, `categoria`, `producto`, `producto_imagen`, `resena`, `pedido` y `detalle_pedido`), alineado con las entidades JPA (`ddl-auto=validate`).
  - [`deploy/apexiron-backend.service`](./deploy/apexiron-backend.service): definición del servicio `systemd` para ejecutar el JAR en producción cargando variables desde `/opt/apexiron/backend.env`.
- **`docs/`** — Documentación técnica y diagramas del proyecto (ver índice en [`docs/README.md`](./docs/README.md)):
  - `docs/base-de-datos/`: diagrama Entidad-Relación (`diagrama-er.webp`).
  - `docs/uml/arquitectura/`: diagramas UML de casos de uso, clases del dominio, componentes/arquitectura en capas y ciclo de estados del pedido.
  - `docs/uml/secuencia/`: diagramas de secuencia de los flujos críticos (autenticación JWT + recuperación OTP, checkout atómico con control de stock/rollback, y gestión de imágenes + reseñas).
- **`.github/workflows/`** — Automatización CI/CD:
  - [`.github/workflows/deploy-master.yml`](./.github/workflows/deploy-master.yml): workflow de GitHub Actions para compilar, probar y desplegar automáticamente el backend al actualizar la rama `master`.
