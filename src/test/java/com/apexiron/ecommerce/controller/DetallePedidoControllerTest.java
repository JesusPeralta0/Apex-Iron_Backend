package com.apexiron.ecommerce.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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

import com.apexiron.ecommerce.dto.DetallePedidoRequestDTO;
import com.apexiron.ecommerce.dto.DetallePedidoResponseDTO;
import com.apexiron.ecommerce.service.DetallePedidoService;

import tools.jackson.databind.ObjectMapper;

// agregue pruebas de controlador con mockmvc para validar rutas, parametros y codigos http de todos los endpoints
@WebMvcTest(DetallePedidoController.class)
@AutoConfigureMockMvc(addFilters = false)
class DetallePedidoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DetallePedidoService detallePedidoService;

    @Test
    @DisplayName("GET /api/detalles-pedido devuelve 200 OK con la lista de detalles")
    void listarTodosDevuelve200() throws Exception {
        List<DetallePedidoResponseDTO> lista = List.of(
                new DetallePedidoResponseDTO(1, 10, 20, "Whey Protein", 2, new BigDecimal("1200.00"), new BigDecimal("2400.00")),
                new DetallePedidoResponseDTO(2, 10, 21, "Creatina", 1, new BigDecimal("450.00"), new BigDecimal("450.00")));
        when(detallePedidoService.listarTodos()).thenReturn(lista);

        mockMvc.perform(get("/api/detalles-pedido"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].idDetalle").value(1))
                .andExpect(jsonPath("$[0].nombreProducto").value("Whey Protein"))
                .andExpect(jsonPath("$[1].idDetalle").value(2));

        verify(detallePedidoService).listarTodos();
    }

    @Test
    @DisplayName("GET /api/detalles-pedido/{id} devuelve 200 OK cuando el detalle existe")
    void obtenerPorIdDevuelve200() throws Exception {
        DetallePedidoResponseDTO dto = new DetallePedidoResponseDTO(
                5, 10, 20, "Whey Protein", 2, new BigDecimal("1200.00"), new BigDecimal("2400.00"));
        when(detallePedidoService.buscarPorId(5)).thenReturn(dto);

        mockMvc.perform(get("/api/detalles-pedido/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idDetalle").value(5))
                .andExpect(jsonPath("$.idPedido").value(10))
                .andExpect(jsonPath("$.idProducto").value(20))
                .andExpect(jsonPath("$.nombreProducto").value("Whey Protein"))
                .andExpect(jsonPath("$.cantidad").value(2));

        verify(detallePedidoService).buscarPorId(5);
    }

    @Test
    @DisplayName("GET /api/detalles-pedido/{id} devuelve 404 cuando no existe el detalle")
    void obtenerPorIdNoEncontradoDevuelve404() throws Exception {
        when(detallePedidoService.buscarPorId(999))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Detalle no encontrado: 999"));

        mockMvc.perform(get("/api/detalles-pedido/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/detalles-pedido/pedido/{idPedido} devuelve 200 OK con los detalles del pedido")
    void listarPorPedidoDevuelve200() throws Exception {
        DetallePedidoResponseDTO dto = new DetallePedidoResponseDTO(
                1, 10, 20, "Whey Protein", 2, new BigDecimal("1200.00"), new BigDecimal("2400.00"));
        when(detallePedidoService.listarPorPedido(10)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/detalles-pedido/pedido/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idPedido").value(10));

        verify(detallePedidoService).listarPorPedido(10);
    }

    @Test
    @DisplayName("GET /api/detalles-pedido/producto/{idProducto} devuelve 200 OK con los detalles del producto")
    void listarPorProductoDevuelve200() throws Exception {
        DetallePedidoResponseDTO dto = new DetallePedidoResponseDTO(
                1, 10, 20, "Whey Protein", 2, new BigDecimal("1200.00"), new BigDecimal("2400.00"));
        when(detallePedidoService.listarPorProducto(20)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/detalles-pedido/producto/20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idProducto").value(20));

        verify(detallePedidoService).listarPorProducto(20);
    }

    @Test
    @DisplayName("POST /api/detalles-pedido devuelve 201 CREATED cuando se crea el detalle")
    void crearDevuelve201() throws Exception {
        DetallePedidoRequestDTO request = new DetallePedidoRequestDTO(10, 20, 3);
        DetallePedidoResponseDTO response = new DetallePedidoResponseDTO(
                50, 10, 20, "Whey Protein", 3, new BigDecimal("1200.00"), new BigDecimal("3600.00"));
        when(detallePedidoService.crear(any(DetallePedidoRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/detalles-pedido")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idDetalle").value(50))
                .andExpect(jsonPath("$.cantidad").value(3))
                .andExpect(jsonPath("$.subtotal").value(3600.00));

        verify(detallePedidoService).crear(any(DetallePedidoRequestDTO.class));
    }

    @Test
    @DisplayName("POST /api/detalles-pedido devuelve 409 CONFLICT cuando no hay stock suficiente")
    void crearSinStockDevuelve409() throws Exception {
        DetallePedidoRequestDTO request = new DetallePedidoRequestDTO(10, 20, 99);
        when(detallePedidoService.crear(any(DetallePedidoRequestDTO.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuficiente"));

        mockMvc.perform(post("/api/detalles-pedido")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("PATCH /api/detalles-pedido/{id}/cantidad devuelve 200 OK al actualizar la cantidad")
    void actualizarCantidadDevuelve200() throws Exception {
        DetallePedidoResponseDTO response = new DetallePedidoResponseDTO(
                50, 10, 20, "Whey Protein", 4, new BigDecimal("1200.00"), new BigDecimal("4800.00"));
        when(detallePedidoService.actualizarCantidad(50, 4)).thenReturn(response);

        mockMvc.perform(patch("/api/detalles-pedido/50/cantidad").param("cantidad", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidad").value(4))
                .andExpect(jsonPath("$.subtotal").value(4800.00));

        verify(detallePedidoService).actualizarCantidad(50, 4);
    }

    @Test
    @DisplayName("DELETE /api/detalles-pedido/{id} devuelve 204 NO_CONTENT al eliminar")
    void eliminarDevuelve204() throws Exception {
        doNothing().when(detallePedidoService).eliminar(50);

        mockMvc.perform(delete("/api/detalles-pedido/50"))
                .andExpect(status().isNoContent());

        verify(detallePedidoService).eliminar(50);
    }

    @Test
    @DisplayName("DELETE /api/detalles-pedido/{id} devuelve 404 cuando el detalle no existe")
    void eliminarNoEncontradoDevuelve404() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Detalle no encontrado"))
                .when(detallePedidoService).eliminar(999);

        mockMvc.perform(delete("/api/detalles-pedido/999"))
                .andExpect(status().isNotFound());
    }
}
