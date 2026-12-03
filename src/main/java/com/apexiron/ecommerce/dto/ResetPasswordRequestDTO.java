package com.apexiron.ecommerce.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// dto para confirmar el codigo de recuperacion y establecer una nueva contrasena
public record ResetPasswordRequestDTO(

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Correo inválido")
    @Size(max = 100, message = "El correo es demasiado largo")
    String correo,

    @NotBlank(message = "El código de verificación es obligatorio")
    @Pattern(regexp = "^\\d{6}$", message = "El código debe contener exactamente 6 dígitos")
    String codigo,

    @NotBlank(message = "La nueva contraseña es obligatoria")
    @Size(min = 8, max = 255, message = "La contraseña debe tener entre 8 y 255 caracteres")
    @Pattern(
        regexp = "^(?=.*[A-Za-z])(?=.*\\d)\\S{8,}$",
        message = "La contraseña debe tener al menos 8 caracteres, incluir letras y números, y no contener espacios"
    )
    String nuevaContrasena

) {}
