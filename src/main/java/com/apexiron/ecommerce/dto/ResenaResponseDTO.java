package com.apexiron.ecommerce.dto;

import java.time.LocalDateTime;

// dto de respuesta para listar y mostrar reseñas en la vista de detalle de producto
public record ResenaResponseDTO(
    Integer idResena,
    Integer idProducto,
    Integer usuarioId,
    String nombreUsuario,
    Integer calificacion,
    String comentario,
    LocalDateTime fechaCreacion
) {}
