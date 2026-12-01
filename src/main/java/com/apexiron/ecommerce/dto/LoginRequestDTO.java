package com.apexiron.ecommerce.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

// se creo este dto para recibir las credenciales al iniciar sesion con validaciones basicas
public record LoginRequestDTO(

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Correo inválido")
    String correo,

    @NotBlank(message = "La contraseña es obligatoria")
    String contrasena

) {}
