package com.apexiron.ecommerce.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// dto para recibir la opinion y calificacion de un cliente sobre un producto
public record ResenaRequestDTO(

    @NotNull(message = "La calificación es obligatoria")
    @Min(value = 1, message = "La calificación mínima es 1")
    @Max(value = 5, message = "La calificación máxima es 5")
    Integer calificacion,

    @NotBlank(message = "El comentario es obligatorio")
    @Size(min = 3, max = 1000, message = "El comentario debe tener entre 3 y 1000 caracteres")
    String comentario

) {}
