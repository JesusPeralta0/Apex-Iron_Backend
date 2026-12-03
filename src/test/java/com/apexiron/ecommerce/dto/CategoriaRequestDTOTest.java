package com.apexiron.ecommerce.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CategoriaRequestDTOTest {

    @Test
    @DisplayName("Constructor vacio y setters almacenan correctamente los campos")
    void constructorVacioYSetters() {
        CategoriaRequestDTO dto = new CategoriaRequestDTO();
        assertNull(dto.getCategoria());
        assertNull(dto.getNombre());
        assertNull(dto.getDescripcion());

        dto.setCategoria("Equipamiento");
        dto.setNombre("Pesas");
        dto.setDescripcion("Mancuernas, discos y barras");

        assertEquals("Equipamiento", dto.getCategoria());
        assertEquals("Pesas", dto.getNombre());
        assertEquals("Mancuernas, discos y barras", dto.getDescripcion());
    }

    @Test
    @DisplayName("Constructor completo asigna todos los valores")
    void constructorCompleto() {
        CategoriaRequestDTO dto = new CategoriaRequestDTO(
                "Suplementos",
                "Proteinas",
                "Proteinas de suero y veganas"
        );

        assertEquals("Suplementos", dto.getCategoria());
        assertEquals("Proteinas", dto.getNombre());
        assertEquals("Proteinas de suero y veganas", dto.getDescripcion());
    }
}
