package com.apexiron.ecommerce.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

class PedidoResponseDTOTest {

  private final ObjectMapper objectMapper = new ObjectMapper();

  @Test
  @DisplayName("Constructor vacio inicializa todos los campos en null")
  void constructorVacioInicializaNulos() {
    PedidoResponseDTO dto = new PedidoResponseDTO();

    assertNull(dto.getIdPedido());
    assertNull(dto.getFechaPedido());
    assertNull(dto.getEstado());
    assertNull(dto.getUsuarioId());
  }

  @Test
  @DisplayName("Constructor con argumentos asigna correctamente todos los campos")
  void constructorConArgumentosAsignaValores() {
    LocalDate fecha = LocalDate.of(2026, 11, 29);

    PedidoResponseDTO dto = new PedidoResponseDTO(10, fecha, "ENTREGADO", 7);

    assertEquals(10, dto.getIdPedido());
    assertEquals(fecha, dto.getFechaPedido());
    assertEquals("ENTREGADO", dto.getEstado());
    assertEquals(7, dto.getUsuarioId());
  }

  @Test
  @DisplayName("Getters y setters modifican y retornan los campos correctamente")
  void gettersYSettersFuncionan() {
    PedidoResponseDTO dto = new PedidoResponseDTO();
    LocalDate fecha = LocalDate.of(2026, 12, 10);

    dto.setIdPedido(25);
    dto.setFechaPedido(fecha);
    dto.setEstado("ENVIADO");
    dto.setUsuarioId(3);

    assertEquals(25, dto.getIdPedido());
    assertEquals(fecha, dto.getFechaPedido());
    assertEquals("ENVIADO", dto.getEstado());
    assertEquals(3, dto.getUsuarioId());
  }

  @Test
  @DisplayName("Serializa y deserializa PedidoResponseDTO a JSON conservando todos los campos")
  void serializacionYDeserializacionJson() {
    LocalDate fecha = LocalDate.of(2026, 11, 29);
    PedidoResponseDTO original = new PedidoResponseDTO(99, fecha, "PENDIENTE", 8);

    String json = objectMapper.writeValueAsString(original);

    assertTrue(json.contains("\"idPedido\":99"));
    assertTrue(json.contains("\"fechaPedido\":\"2026-11-29\""));
    assertTrue(json.contains("\"estado\":\"PENDIENTE\""));
    assertTrue(json.contains("\"usuarioId\":8"));

    PedidoResponseDTO reconstruido = objectMapper.readValue(json, PedidoResponseDTO.class);
    assertEquals(original.getIdPedido(), reconstruido.getIdPedido());
    assertEquals(original.getFechaPedido(), reconstruido.getFechaPedido());
    assertEquals(original.getEstado(), reconstruido.getEstado());
    assertEquals(original.getUsuarioId(), reconstruido.getUsuarioId());
  }
}
