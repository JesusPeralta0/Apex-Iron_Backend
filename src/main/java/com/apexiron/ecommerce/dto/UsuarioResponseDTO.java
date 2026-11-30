package com.apexiron.ecommerce.dto;

/**
 * DTO utilizado para exponer la información pública
 * de un usuario a través de la API.
 *
 * No incluye información sensible como la contraseña.
 *
 * @param id identificador único del usuario
 * @param nombre nombre del usuario
 * @param apellido apellido del usuario
 * @param correo dirección de correo electrónico
 * @param telefono número telefónico del usuario
 * @param direccion dirección del usuario
 * @param isAdmin indica si el usuario posee privilegios de administrador
 */
public record UsuarioResponseDTO(
  Integer id,
  String nombre,
  String apellido,
  String correo,
  String telefono,
  String direccion,
  Boolean isAdmin
) {}