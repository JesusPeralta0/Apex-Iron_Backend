package com.apexiron.ecommerce.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

// agregue estas pruebas para validar el nuevo constructor y el campo nombreproducto en el dto de respuesta
class DetallePedidoResponseDTOTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Constructor vacio inicializa todos los campos en null")
    void constructorVacioInicializaNulos() {
        DetallePedidoResponseDTO dto = new DetallePedidoResponseDTO();

        assertNull(dto.getIdDetalle());
        assertNull(dto.getIdPedido());
        assertNull(dto.getIdProducto());
        assertNull(dto.getNombreProducto());
        assertNull(dto.getCantidad());
        assertNull(dto.getPrecioUnitario());
        assertNull(dto.getSubtotal());
    }

    @Test
    @DisplayName("Constructor completo asigna todos los campos incluyendo nombreProducto")
    void constructorCompletoAsignaValores() {
        DetallePedidoResponseDTO dto = new DetallePedidoResponseDTO(
                1, 2, 3, "Whey Protein", 2, new BigDecimal("500.00"), new BigDecimal("1000.00"));

        assertEquals(1, dto.getIdDetalle());
        assertEquals(2, dto.getIdPedido());
        assertEquals(3, dto.getIdProducto());
        assertEquals("Whey Protein", dto.getNombreProducto());
        assertEquals(2, dto.getCantidad());
        assertEquals(0, new BigDecimal("500.00").compareTo(dto.getPrecioUnitario()));
        assertEquals(0, new BigDecimal("1000.00").compareTo(dto.getSubtotal()));
    }

    @Test
    @DisplayName("Serializa y deserializa DetallePedidoResponseDTO conservando todos los campos")
    void serializacionYDeserializacionJson() {
        DetallePedidoResponseDTO original = new DetallePedidoResponseDTO(
                15, 4, 9, "Creatina 300g", 3, new BigDecimal("350.50"), new BigDecimal("1051.50"));

        String json = objectMapper.writeValueAsString(original);

        assertTrue(json.contains("\"idDetalle\":15"));
        assertTrue(json.contains("\"idPedido\":4"));
        assertTrue(json.contains("\"idProducto\":9"));
        assertTrue(json.contains("\"nombreProducto\":\"Creatina 300g\""));
        assertTrue(json.contains("\"cantidad\":3"));

        DetallePedidoResponseDTO reconstruido = objectMapper.readValue(json, DetallePedidoResponseDTO.class);
        assertEquals(original.getIdDetalle(), reconstruido.getIdDetalle());
        assertEquals(original.getIdPedido(), reconstruido.getIdPedido());
        assertEquals(original.getIdProducto(), reconstruido.getIdProducto());
        assertEquals(original.getNombreProducto(), reconstruido.getNombreProducto());
        assertEquals(original.getCantidad(), reconstruido.getCantidad());
        assertEquals(0, original.getPrecioUnitario().compareTo(reconstruido.getPrecioUnitario()));
        assertEquals(0, original.getSubtotal().compareTo(reconstruido.getSubtotal()));
    }
}
