package com.apexiron.ecommerce.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CategoriaResponseDTOTest {

    @Test
    @DisplayName("Constructor vacio y setters almacenan correctamente los campos")
    void constructorVacioYSetters() {
        CategoriaResponseDTO dto = new CategoriaResponseDTO();
        assertNull(dto.getIdCategoria());
        assertNull(dto.getCategoria());
        assertNull(dto.getNombre());
        assertNull(dto.getDescripcion());

        dto.setIdCategoria(1);
        dto.setCategoria("Equipamiento");
        dto.setNombre("Cardio");
        dto.setDescripcion("Cintas, bicicletas y remos");

        assertEquals(1, dto.getIdCategoria());
        assertEquals("Equipamiento", dto.getCategoria());
        assertEquals("Cardio", dto.getNombre());
        assertEquals("Cintas, bicicletas y remos", dto.getDescripcion());
    }

    @Test
    @DisplayName("Constructor completo asigna todos los valores")
    void constructorCompleto() {
        CategoriaResponseDTO dto = new CategoriaResponseDTO(
                2,
                "Accesorios",
                "Guantes",
                "Guantes de entrenamiento con soporte de muneca"
        );

        assertEquals(2, dto.getIdCategoria());
        assertEquals("Accesorios", dto.getCategoria());
        assertEquals("Guantes", dto.getNombre());
        assertEquals("Guantes de entrenamiento con soporte de muneca", dto.getDescripcion());
    }
}
