package com.apexiron.ecommerce.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// dto para solicitar el reenvio de un codigo de verificacion de correo
public record ResendVerificationRequestDTO(

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Correo inválido")
    @Size(max = 100, message = "El correo es demasiado largo")
    String correo

) {}
