package com.apexiron.ecommerce.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

// agregue estas pruebas para verificar que el dto de entrada serializa y deserializa correctamente
class DetallePedidoRequestDTOTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Constructor vacio inicializa todos los campos en null")
    void constructorVacioInicializaNulos() {
        DetallePedidoRequestDTO dto = new DetallePedidoRequestDTO();

        assertNull(dto.getIdPedido());
        assertNull(dto.getIdProducto());
        assertNull(dto.getCantidad());
    }

    @Test
    @DisplayName("Constructor con argumentos asigna correctamente los campos")
    void constructorConArgumentosAsignaValores() {
        DetallePedidoRequestDTO dto = new DetallePedidoRequestDTO(1, 5, 3);

        assertEquals(1, dto.getIdPedido());
        assertEquals(5, dto.getIdProducto());
        assertEquals(3, dto.getCantidad());
    }

    @Test
    @DisplayName("Getters y setters modifican y retornan los campos correctamente")
    void gettersYSettersFuncionan() {
        DetallePedidoRequestDTO dto = new DetallePedidoRequestDTO();

        dto.setIdPedido(10);
        dto.setIdProducto(20);
        dto.setCantidad(4);

        assertEquals(10, dto.getIdPedido());
        assertEquals(20, dto.getIdProducto());
        assertEquals(4, dto.getCantidad());
    }

    @Test
    @DisplayName("Deserializa y serializa JSON valido de DetallePedidoRequestDTO")
    void serializacionYDeserializacionJson() {
        String json = """
                {
                  "idPedido": 7,
                  "idProducto": 12,
                  "cantidad": 2
                }
                """;

        DetallePedidoRequestDTO dto = objectMapper.readValue(json, DetallePedidoRequestDTO.class);

        assertEquals(7, dto.getIdPedido());
        assertEquals(12, dto.getIdProducto());
        assertEquals(2, dto.getCantidad());

        String salida = objectMapper.writeValueAsString(dto);
        assertTrue(salida.contains("\"idPedido\":7"));
        assertTrue(salida.contains("\"idProducto\":12"));
        assertTrue(salida.contains("\"cantidad\":2"));
    }
}
