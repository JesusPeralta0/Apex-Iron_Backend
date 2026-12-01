# Apex Iron. Backend

API REST para el e-commerce de Apex Iron desarrollada por el equipo Binry Minds utilizando con Spring Boot, Spring Data JPA, Spring Security (JWT + BCrypt) y MySQL.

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

2. Cargar el esquema de tablas en `deploy/schema.sql` (desde MySQL Workbench o terminal):

```bash
mysql -u root -p apexiron_db < deploy/schema.sql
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
- **Autenticación (`/api/auth`):** `POST /register`, `POST /login` (públicos) y `GET /me` (autenticado)
- **Categorías (`/api/categorias`):** `GET` públicos; `POST`, `PUT`, `DELETE` exclusivos para administradores
- **Productos (`/api/productos`):** `GET` públicos (con filtros `?categoriaId=`, `?nombre=`, `?disponibles=`); `POST`, `PUT`, `PATCH /{id}/stock`, `DELETE` exclusivos para administradores
- **Usuarios (`/api/usuarios`):** `GET` (lista) y `POST` solo administradores; `GET /{id}`, `PUT /{id}` (contraseña opcional) y `DELETE /{id}` para el propietario o administrador
- **Pedidos (`/api/pedidos`):** `POST`, `GET /{id}` y `GET /usuario/{usuarioId}` para el propietario o administrador; listados globales, filtros por estado/fecha, `PUT`, `PATCH /{id}/estado` y `DELETE` solo administradores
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
