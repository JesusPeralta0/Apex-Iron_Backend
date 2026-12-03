package com.apexiron.ecommerce.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

class PedidoRequestDTOTest {

  private final ObjectMapper objectMapper = new ObjectMapper();

  @Test
  @DisplayName("Constructor vacio inicializa todos los campos en null")
  void constructorVacioInicializaNulos() {
    PedidoRequestDTO dto = new PedidoRequestDTO();

    assertNull(dto.getFechaPedido());
    assertNull(dto.getEstado());
    assertNull(dto.getUsuarioId());
  }

  @Test
  @DisplayName("Constructor con argumentos asigna correctamente los campos")
  void constructorConArgumentosAsignaValores() {
    LocalDate fecha = LocalDate.of(2026, 11, 29);

    PedidoRequestDTO dto = new PedidoRequestDTO(fecha, "PENDIENTE", 3);

    assertEquals(fecha, dto.getFechaPedido());
    assertEquals("PENDIENTE", dto.getEstado());
    assertEquals(3, dto.getUsuarioId());
  }

  @Test
  @DisplayName("Getters y setters modifican y leen los valores correctamente")
  void gettersYSettersFuncionan() {
    PedidoRequestDTO dto = new PedidoRequestDTO();
    LocalDate fecha = LocalDate.of(2026, 12, 15);

    dto.setFechaPedido(fecha);
    dto.setEstado("EN_PROCESO");
    dto.setUsuarioId(9);

    assertEquals(fecha, dto.getFechaPedido());
    assertEquals("EN_PROCESO", dto.getEstado());
    assertEquals(9, dto.getUsuarioId());
  }

  @Test
  @DisplayName("Deserializa JSON valido a PedidoRequestDTO con formato ISO de fecha")
  void deserializacionJsonValido() {
    String json = """
        {
          "fechaPedido": "2026-11-29",
          "estado": "PENDIENTE",
          "usuarioId": 12
        }
        """;

    PedidoRequestDTO dto = objectMapper.readValue(json, PedidoRequestDTO.class);

    assertEquals(LocalDate.of(2026, 11, 29), dto.getFechaPedido());
    assertEquals("PENDIENTE", dto.getEstado());
    assertEquals(12, dto.getUsuarioId());
  }

  @Test
  @DisplayName("Deserializa JSON sin fechaPedido dejando el campo en null")
  void deserializacionJsonSinFecha() {
    String json = """
        {
          "estado": "PENDIENTE",
          "usuarioId": 4
        }
        """;

    PedidoRequestDTO dto = objectMapper.readValue(json, PedidoRequestDTO.class);

    assertNull(dto.getFechaPedido());
    assertEquals("PENDIENTE", dto.getEstado());
    assertEquals(4, dto.getUsuarioId());
  }

  @Test
  @DisplayName("Serializa PedidoRequestDTO a JSON con los nombres de campos esperados")
  void serializacionJson() {
    PedidoRequestDTO dto = new PedidoRequestDTO(LocalDate.of(2026, 11, 29), "PAGADO", 5);

    String json = objectMapper.writeValueAsString(dto);

    assertTrue(json.contains("\"fechaPedido\":\"2026-11-29\""));
    assertTrue(json.contains("\"estado\":\"PAGADO\""));
    assertTrue(json.contains("\"usuarioId\":5"));
  }
}
