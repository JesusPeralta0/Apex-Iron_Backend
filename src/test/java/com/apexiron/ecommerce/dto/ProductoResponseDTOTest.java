package com.apexiron.ecommerce.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProductoResponseDTOTest {

    @Test
    @DisplayName("Constructor vacio y setters almacenan correctamente los campos")
    void constructorVacioYSetters() {
        ProductoResponseDTO dto = new ProductoResponseDTO();
        assertNull(dto.getIdProducto());
        assertNull(dto.getNombre());
        assertNull(dto.getDescripcion());
        assertNull(dto.getPrecio());
        assertNull(dto.getStock());
        assertNull(dto.getCategoriaId());
        assertNull(dto.getCategoriaNombre());

        dto.setIdProducto(10);
        dto.setNombre("Mancuerna 20kg");
        dto.setDescripcion("Mancuerna hexagonal de caucho");
        dto.setPrecio(new BigDecimal("850.00"));
        dto.setStock(8);
        dto.setCategoriaId(3);
        dto.setCategoriaNombre("Pesas");

        assertEquals(10, dto.getIdProducto());
        assertEquals("Mancuerna 20kg", dto.getNombre());
        assertEquals("Mancuerna hexagonal de caucho", dto.getDescripcion());
        assertEquals(new BigDecimal("850.00"), dto.getPrecio());
        assertEquals(8, dto.getStock());
        assertEquals(3, dto.getCategoriaId());
        assertEquals("Pesas", dto.getCategoriaNombre());
    }

    @Test
    @DisplayName("Constructor completo asigna todos los valores")
    void constructorCompleto() {
        ProductoResponseDTO dto = new ProductoResponseDTO(
                5,
                "Barra Olimpica",
                "Barra de acero 20kg",
                new BigDecimal("3500.00"),
                4,
                1,
                "Equipamiento"
        );

        assertEquals(5, dto.getIdProducto());
        assertEquals("Barra Olimpica", dto.getNombre());
        assertEquals("Barra de acero 20kg", dto.getDescripcion());
        assertEquals(new BigDecimal("3500.00"), dto.getPrecio());
        assertEquals(4, dto.getStock());
        assertEquals(1, dto.getCategoriaId());
        assertEquals("Equipamiento", dto.getCategoriaNombre());
    }
}
