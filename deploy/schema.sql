-- esquema corregido
-- alineado con las entidades JPA (Hibernate 7 / spring.jpa.hibernate.ddl-auto=validate)
-- y con los errores del diagrama entidad-relacion que teniamos:
--   * producto: id_producto como unica PK, categoria_id_categoria solo como FK (sin detalle_id_detalle)
--   * usuario: contrasena VARCHAR(255) y is_admin con valor por defecto 0
--   * detalle_pedido: PK simple id_detalle, FKs a pedido y producto, precio_unitario y subtotal

-- Uso desde terminal (forzando UTF-8 para preservar la 'ñ' en `contraseña`):
-- mysql --default-character-set=utf8mb4 -u <usuario> -p < deploy/schema.sql
-- En MySQL Workbench basta abrir este archivo y ejecutarlo completo.

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS apexiron_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE apexiron_db;

CREATE TABLE IF NOT EXISTS usuario (
    id_usuario INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(45) NOT NULL,
    apellido VARCHAR(45) NOT NULL,
    -- se actualizaron las longitudes de correo y telefono para que coincidan con la entidad usuario y evitar rechazos en mysql
    correo VARCHAR(100) NOT NULL,
    `contraseña` VARCHAR(255) NOT NULL,
    telefono VARCHAR(10) NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    is_admin BIT(1) NOT NULL DEFAULT 0,
    email_verificado BIT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (id_usuario),
    CONSTRAINT uk_usuario_correo UNIQUE (correo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS password_reset_token (
    id_token INT NOT NULL AUTO_INCREMENT,
    usuario_id_usuario INT NOT NULL,
    codigo_hash VARCHAR(255) NOT NULL,
    fecha_expiracion DATETIME NOT NULL,
    intentos INT NOT NULL DEFAULT 0,
    usado BIT(1) NOT NULL DEFAULT 0,
    fecha_creacion DATETIME NOT NULL,
    PRIMARY KEY (id_token),
    INDEX idx_reset_token_usuario (usuario_id_usuario),
    CONSTRAINT fk_reset_token_usuario
        FOREIGN KEY (usuario_id_usuario)
        REFERENCES usuario (id_usuario)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS email_verification_token (
    id_token INT NOT NULL AUTO_INCREMENT,
    usuario_id_usuario INT NOT NULL,
    codigo_hash VARCHAR(255) NOT NULL,
    fecha_expiracion DATETIME NOT NULL,
    intentos INT NOT NULL DEFAULT 0,
    usado BIT(1) NOT NULL DEFAULT 0,
    fecha_creacion DATETIME NOT NULL,
    PRIMARY KEY (id_token),
    INDEX idx_email_verif_usuario (usuario_id_usuario),
    CONSTRAINT fk_email_verif_usuario
        FOREIGN KEY (usuario_id_usuario)
        REFERENCES usuario (id_usuario)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS categoria (
    id_categoria INT NOT NULL AUTO_INCREMENT,
    categoria VARCHAR(80) NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    descripcion TEXT NOT NULL,
    PRIMARY KEY (id_categoria)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS producto (
    id_producto INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT NOT NULL,
    caracteristicas_tecnicas TEXT NULL,
    precio DECIMAL(10, 2) NOT NULL,
    stock INT NOT NULL,
    marca VARCHAR(60) NOT NULL,
    modelo VARCHAR(80) NOT NULL,
    calificacion DECIMAL(2, 1) NULL DEFAULT NULL,
    categoria_id_categoria INT NOT NULL,
    PRIMARY KEY (id_producto),
    INDEX idx_producto_categoria (categoria_id_categoria),
    CONSTRAINT fk_producto_categoria
        FOREIGN KEY (categoria_id_categoria)
        REFERENCES categoria (id_categoria)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS producto_imagen (
    id_imagen INT NOT NULL AUTO_INCREMENT,
    id_producto INT NOT NULL,
    url VARCHAR(500) NOT NULL,
    orden INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id_imagen),
    INDEX idx_producto_imagen_producto (id_producto),
    CONSTRAINT fk_producto_imagen_producto
        FOREIGN KEY (id_producto)
        REFERENCES producto (id_producto)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS resena (
    id_resena INT NOT NULL AUTO_INCREMENT,
    id_producto INT NOT NULL,
    usuario_id_usuario INT NOT NULL,
    calificacion INT NOT NULL,
    comentario TEXT NOT NULL,
    fecha_creacion DATETIME NOT NULL,
    PRIMARY KEY (id_resena),
    INDEX idx_resena_producto (id_producto),
    INDEX idx_resena_usuario (usuario_id_usuario),
    CONSTRAINT fk_resena_producto
        FOREIGN KEY (id_producto)
        REFERENCES producto (id_producto)
        ON DELETE CASCADE,
    CONSTRAINT fk_resena_usuario
        FOREIGN KEY (usuario_id_usuario)
        REFERENCES usuario (id_usuario)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pedido (
    id_pedido INT NOT NULL AUTO_INCREMENT,
    fecha_pedido DATE NOT NULL,
    estado VARCHAR(45) NOT NULL,
    usuario_id_usuario INT NOT NULL,
    metodo_pago VARCHAR(45) NULL,
    nombre_envio VARCHAR(100) NULL,
    telefono_envio VARCHAR(10) NULL,
    direccion_envio VARCHAR(255) NULL,
    referencia_pago VARCHAR(45) NULL,
    PRIMARY KEY (id_pedido),
    INDEX idx_pedido_usuario (usuario_id_usuario),
    CONSTRAINT fk_pedido_usuario
        FOREIGN KEY (usuario_id_usuario)
        REFERENCES usuario (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS detalle_pedido (
    id_detalle INT NOT NULL AUTO_INCREMENT,
    id_pedido INT NOT NULL,
    id_producto INT NOT NULL,
    cantidad INT NOT NULL,
    precio_unitario DECIMAL(10, 2) NOT NULL,
    subtotal DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (id_detalle),
    INDEX idx_detalle_pedido (id_pedido),
    INDEX idx_detalle_producto (id_producto),
    CONSTRAINT fk_detalle_pedido
        FOREIGN KEY (id_pedido)
        REFERENCES pedido (id_pedido),
    CONSTRAINT fk_detalle_producto
        FOREIGN KEY (id_producto)
        REFERENCES producto (id_producto)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
