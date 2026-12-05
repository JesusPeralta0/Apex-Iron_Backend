package com.apexiron.ecommerce.dto;

// respuesta del registro cuando el usuario debe confirmar su correo mediante codigo OTP
public record RegisterResponseDTO(
    String message,
    String correo,
    boolean requiereVerificacion
) {}
