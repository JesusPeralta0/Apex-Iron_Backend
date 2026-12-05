package com.apexiron.ecommerce.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// dto para verificar el correo de un usuario recien registrado mediante codigo OTP de 6 digitos
public record VerifyEmailRequestDTO(

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Correo inválido")
    @Size(max = 100, message = "El correo es demasiado largo")
    String correo,

    @NotBlank(message = "El código de verificación es obligatorio")
    @Pattern(regexp = "^\\d{6}$", message = "El código debe contener exactamente 6 dígitos")
    String codigo

) {}
