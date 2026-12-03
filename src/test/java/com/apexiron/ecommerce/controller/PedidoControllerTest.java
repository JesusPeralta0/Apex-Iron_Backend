package com.apexiron.ecommerce.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.PedidoRequestDTO;
import com.apexiron.ecommerce.dto.PedidoResponseDTO;
import com.apexiron.ecommerce.service.PedidoService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(PedidoController.class)
@AutoConfigureMockMvc(addFilters = false)
class PedidoControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private PedidoService pedidoService;

  @Test
  @DisplayName("GET /api/pedidos devuelve 200 OK con la lista de pedidos")
  void obtenerTodosDevuelve200() throws Exception {
    List<PedidoResponseDTO> pedidos = List.of(
        new PedidoResponseDTO(1, LocalDate.of(2026, 11, 28), "PENDIENTE", 10),
        new PedidoResponseDTO(2, LocalDate.of(2026, 11, 29), "ENVIADO", 11));
    when(pedidoService.obtenerTodos()).thenReturn(pedidos);

    mockMvc.perform(get("/api/pedidos"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].idPedido").value(1))
        .andExpect(jsonPath("$[0].fechaPedido").value("2026-11-28"))
        .andExpect(jsonPath("$[0].estado").value("PENDIENTE"))
        .andExpect(jsonPath("$[0].usuarioId").value(10))
        .andExpect(jsonPath("$[1].idPedido").value(2))
        .andExpect(jsonPath("$[1].estado").value("ENVIADO"));

    verify(pedidoService).obtenerTodos();
  }

  @Test
  @DisplayName("GET /api/pedidos/{id} devuelve 200 OK cuando el pedido existe")
  void obtenerPorIdDevuelve200() throws Exception {
    PedidoResponseDTO dto = new PedidoResponseDTO(5, LocalDate.of(2026, 11, 29), "PAGADO", 3);
    when(pedidoService.obtenerPorId(5)).thenReturn(dto);

    mockMvc.perform(get("/api/pedidos/5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.idPedido").value(5))
        .andExpect(jsonPath("$.fechaPedido").value("2026-11-29"))
        .andExpect(jsonPath("$.estado").value("PAGADO"))
        .andExpect(jsonPath("$.usuarioId").value(3));

    verify(pedidoService).obtenerPorId(5);
  }

  @Test
  @DisplayName("GET /api/pedidos/{id} devuelve 404 cuando el servicio lanza NOT_FOUND")
  void obtenerPorIdNoEncontradoDevuelve404() throws Exception {
    when(pedidoService.obtenerPorId(999))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado"));

    mockMvc.perform(get("/api/pedidos/999"))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("GET /api/pedidos/usuario/{usuarioId} devuelve 200 OK con pedidos del usuario")
  void obtenerPorUsuarioDevuelve200() throws Exception {
    List<PedidoResponseDTO> pedidos = List.of(
        new PedidoResponseDTO(3, LocalDate.of(2026, 11, 29), "PENDIENTE", 7));
    when(pedidoService.obtenerPorUsuario(7)).thenReturn(pedidos);

    mockMvc.perform(get("/api/pedidos/usuario/7"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].idPedido").value(3))
        .andExpect(jsonPath("$[0].usuarioId").value(7));

    verify(pedidoService).obtenerPorUsuario(7);
  }

  @Test
  @DisplayName("GET /api/pedidos/estado/{estado} devuelve 200 OK con pedidos filtrados")
  void obtenerPorEstadoDevuelve200() throws Exception {
    List<PedidoResponseDTO> pedidos = List.of(
        new PedidoResponseDTO(4, LocalDate.of(2026, 11, 29), "ENVIADO", 2));
    when(pedidoService.obtenerPorEstado("ENVIADO")).thenReturn(pedidos);

    mockMvc.perform(get("/api/pedidos/estado/ENVIADO"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].estado").value("ENVIADO"));

    verify(pedidoService).obtenerPorEstado("ENVIADO");
  }

  @Test
  @DisplayName("GET /api/pedidos/fecha/{fecha} devuelve 200 OK con pedidos filtrados por fecha")
  void obtenerPorFechaDevuelve200() throws Exception {
    LocalDate fecha = LocalDate.of(2026, 11, 29);
    List<PedidoResponseDTO> pedidos = List.of(
        new PedidoResponseDTO(6, fecha, "PENDIENTE", 2));
    when(pedidoService.obtenerPorFecha(fecha)).thenReturn(pedidos);

    mockMvc.perform(get("/api/pedidos/fecha/2026-11-29"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].idPedido").value(6))
        .andExpect(jsonPath("$[0].fechaPedido").value("2026-11-29"));

    verify(pedidoService).obtenerPorFecha(fecha);
  }

  @Test
  @DisplayName("POST /api/pedidos devuelve 201 CREATED con el pedido creado")
  void crearDevuelve201() throws Exception {
    PedidoRequestDTO request = new PedidoRequestDTO(LocalDate.of(2026, 11, 29), "PENDIENTE", 1);
    PedidoResponseDTO response = new PedidoResponseDTO(10, LocalDate.of(2026, 11, 29), "PENDIENTE", 1);

    when(pedidoService.crear(any(PedidoRequestDTO.class))).thenReturn(response);

    mockMvc.perform(post("/api/pedidos")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.idPedido").value(10))
        .andExpect(jsonPath("$.fechaPedido").value("2026-11-29"))
        .andExpect(jsonPath("$.estado").value("PENDIENTE"))
        .andExpect(jsonPath("$.usuarioId").value(1));

    verify(pedidoService).crear(any(PedidoRequestDTO.class));
  }

  @Test
  @DisplayName("POST /api/pedidos devuelve 400 BAD_REQUEST cuando el servicio rechaza datos invalidos")
  void crearInvalidoDevuelve400() throws Exception {
    PedidoRequestDTO request = new PedidoRequestDTO(LocalDate.of(2026, 11, 29), "", null);
    when(pedidoService.crear(any(PedidoRequestDTO.class)))
        .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "El id de usuario es obligatorio"));

    mockMvc.perform(post("/api/pedidos")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("PUT /api/pedidos/{id} devuelve 200 OK con el pedido actualizado")
  void actualizarDevuelve200() throws Exception {
    PedidoRequestDTO request = new PedidoRequestDTO(LocalDate.of(2026, 12, 1), "ENVIADO", 2);
    PedidoResponseDTO response = new PedidoResponseDTO(10, LocalDate.of(2026, 12, 1), "ENVIADO", 2);

    when(pedidoService.actualizar(eq(10), any(PedidoRequestDTO.class))).thenReturn(response);

    mockMvc.perform(put("/api/pedidos/10")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.idPedido").value(10))
        .andExpect(jsonPath("$.fechaPedido").value("2026-12-01"))
        .andExpect(jsonPath("$.estado").value("ENVIADO"))
        .andExpect(jsonPath("$.usuarioId").value(2));

    verify(pedidoService).actualizar(eq(10), any(PedidoRequestDTO.class));
  }

  @Test
  @DisplayName("PATCH /api/pedidos/{id}/estado actualiza solo el estado y devuelve 200 OK")
  void actualizarEstadoDevuelve200() throws Exception {
    PedidoResponseDTO response = new PedidoResponseDTO(10, LocalDate.of(2026, 11, 29), "ENTREGADO", 2);
    when(pedidoService.actualizarEstado(10, "ENTREGADO")).thenReturn(response);

    mockMvc.perform(patch("/api/pedidos/10/estado")
            .param("estado", "ENTREGADO"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.idPedido").value(10))
        .andExpect(jsonPath("$.estado").value("ENTREGADO"));

    verify(pedidoService).actualizarEstado(10, "ENTREGADO");
  }

  @Test
  @DisplayName("PATCH /api/pedidos/{id}/estado sin parametro estado devuelve 400 BAD_REQUEST")
  void actualizarEstadoSinParametroDevuelve400() throws Exception {
    mockMvc.perform(patch("/api/pedidos/10/estado"))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("DELETE /api/pedidos/{id} devuelve 204 NO_CONTENT cuando elimina correctamente")
  void eliminarDevuelve204() throws Exception {
    doNothing().when(pedidoService).eliminar(10);

    mockMvc.perform(delete("/api/pedidos/10"))
        .andExpect(status().isNoContent());

    verify(pedidoService).eliminar(10);
  }

  @Test
  @DisplayName("DELETE /api/pedidos/{id} devuelve 404 cuando el pedido no existe")
  void eliminarInexistenteDevuelve404() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado"))
        .when(pedidoService).eliminar(999);

    mockMvc.perform(delete("/api/pedidos/999"))
        .andExpect(status().isNotFound());
  }
}
