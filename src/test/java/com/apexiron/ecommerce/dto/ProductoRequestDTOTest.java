package com.apexiron.ecommerce.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProductoRequestDTOTest {

    @Test
    @DisplayName("Constructor vacio y setters almacenan correctamente los campos")
    void constructorVacioYSetters() {
        ProductoRequestDTO dto = new ProductoRequestDTO();
        assertNull(dto.getNombre());
        assertNull(dto.getDescripcion());
        assertNull(dto.getCaracteristicasTecnicas());
        assertNull(dto.getPrecio());
        assertNull(dto.getStock());
        assertNull(dto.getCategoriaId());

        dto.setNombre("Creatina Monohidratada");
        dto.setDescripcion("300g sin sabor");
        dto.setCaracteristicasTecnicas("Formato: DIMM | Tipo: DDR5");
        dto.setPrecio(new BigDecimal("499.90"));
        dto.setStock(20);
        dto.setCategoriaId(2);

        assertEquals("Creatina Monohidratada", dto.getNombre());
        assertEquals("300g sin sabor", dto.getDescripcion());
        assertEquals("Formato: DIMM | Tipo: DDR5", dto.getCaracteristicasTecnicas());
        assertEquals(new BigDecimal("499.90"), dto.getPrecio());
        assertEquals(20, dto.getStock());
        assertEquals(2, dto.getCategoriaId());
    }

    @Test
    @DisplayName("Constructor completo asigna todos los valores")
    void constructorCompleto() {
        ProductoRequestDTO dto = new ProductoRequestDTO(
                "Whey Protein",
                "Proteina aislada 2kg",
                new BigDecimal("1299.50"),
                15,
                1
        );

        assertEquals("Whey Protein", dto.getNombre());
        assertEquals("Proteina aislada 2kg", dto.getDescripcion());
        assertEquals(new BigDecimal("1299.50"), dto.getPrecio());
        assertEquals(15, dto.getStock());
        assertEquals(1, dto.getCategoriaId());

        ProductoRequestDTO completo = new ProductoRequestDTO(
                "Procesador AMD Ryzen 5 7600",
                "Zen 4",
                "Socket: AM5 | RAM: DDR5",
                new BigDecimal("3999.00"),
                18,
                1,
                "AMD",
                "100-100001015BOX",
                new BigDecimal("4.8"),
                java.util.List.of("/res/productos/ryzen-vf.png"));
        assertEquals("Socket: AM5 | RAM: DDR5", completo.getCaracteristicasTecnicas());
        assertEquals("AMD", completo.getMarca());
        assertEquals("100-100001015BOX", completo.getModelo());
        assertEquals(new BigDecimal("4.8"), completo.getCalificacion());
        assertEquals(java.util.List.of("/res/productos/ryzen-vf.png"), completo.getImagenes());
    }
}
