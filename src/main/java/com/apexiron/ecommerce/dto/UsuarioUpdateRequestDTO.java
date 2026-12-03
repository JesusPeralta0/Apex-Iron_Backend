package com.apexiron.ecommerce.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// se creo un dto separado para la actualizacion de usuarios porque al editar datos del perfil no debe ser obligatorio volver a enviar la contrasena
public record UsuarioUpdateRequestDTO(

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

  @Size(max = 255, message = "La contraseña no puede superar los 255 caracteres")
  @Pattern(
    regexp = "^$|^(?=.*[A-Za-z])(?=.*\\d)\\S{8,}$",
    message = "La contraseña debe tener al menos 8 caracteres, incluir letras y números, y no contener espacios"
  )
  String contrasena,

  @NotBlank(message = "El teléfono es obligatorio")
  @Pattern(regexp = "\\d{10}", message = "El teléfono debe contener exactamente 10 dígitos")
  String telefono,

  @NotBlank(message = "La dirección es obligatoria")
  @Size(max = 255, message = "La dirección no puede superar los 255 caracteres")
  String direccion

) {}
