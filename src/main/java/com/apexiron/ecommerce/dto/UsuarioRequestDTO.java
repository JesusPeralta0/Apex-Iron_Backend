package com.apexiron.ecommerce.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO utilizado para recibir la información necesaria
 * para registrar un nuevo usuario en el sistema.
 *
 * @param nombre nombre del usuario
 * @param apellido apellido del usuario
 * @param correo dirección de correo electrónico única
 * @param contrasena contraseña proporcionada por el usuario
 * @param telefono número telefónico del usuario
 * @param direccion dirección de residencia del usuario
 */
public record UsuarioRequestDTO(

  @NotBlank(message = "El nombre es obligatorio")
  @Size(max = 45)
  String nombre,

  @NotBlank(message = "El apellido es obligatorio")
  @Size(max = 45)
  String apellido,

  @NotBlank(message = "El correo es obligatorio")
  @Email(message = "Correo inválido")
  String correo,

  @NotBlank(message = "La contraseña es obligatoria")
  @Size(min = 8, max = 255)
  String contrasena,

  @NotBlank(message = "El teléfono es obligatorio")
  @Size(max = 10)
  String telefono,

  @NotBlank(message = "La dirección es obligatoria")
  @Size(max = 150)
  String direccion

) {}
