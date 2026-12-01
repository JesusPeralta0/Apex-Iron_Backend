package com.apexiron.ecommerce.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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
  @Size(max = 45, message = "El nombre no puede superar los 45 caracteres")
  String nombre,

  @NotBlank(message = "El apellido es obligatorio")
  @Size(max = 45, message = "El apellido no puede superar los 45 caracteres")
  String apellido,

  @NotBlank(message = "El correo es obligatorio")
  @Email(message = "Correo inválido")
  @Size(max = 100, message = "El correo es demasiado largo")
  String correo,

  @NotBlank(message = "La contraseña es obligatoria")
  @Size(min = 8, max = 255, message = "La contraseña debe tener entre 8 y 255 caracteres")
  // se cambio la expresion regular de la contrasena y se agrego un mensaje en espanol porque la anterior bloqueaba simbolos especiales validos y mostraba un error tecnico poco claro
  @Pattern(
    regexp = "^(?=.*[A-Za-z])(?=.*\\d)\\S{8,}$",
    message = "La contraseña debe tener al menos 8 caracteres, incluir letras y números, y no contener espacios"
  )
  String contrasena,

  @NotBlank(message = "El teléfono es obligatorio")
  @Pattern(regexp = "\\d{10}", message = "El teléfono debe contener exactamente 10 dígitos")
  String telefono,

  @NotBlank(message = "La dirección es obligatoria")
  @Size(max = 150, message = "La dirección no puede superar los 150 caracteres")
  String direccion

) {}
