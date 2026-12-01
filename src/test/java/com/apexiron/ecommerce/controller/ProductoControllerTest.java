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

import com.apexiron.ecommerce.dto.ProductoRequestDTO;
import com.apexiron.ecommerce.dto.ProductoResponseDTO;
import com.apexiron.ecommerce.service.ProductoService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(ProductoController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProductoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductoService productoService;

    @Test
    @DisplayName("GET /api/productos devuelve 200 OK y reenvia filtros opcionales")
    void listarProductosDevuelve200() throws Exception {
        List<ProductoResponseDTO> lista = List.of(
                new ProductoResponseDTO(1, "Whey Protein", "Proteina 2kg", new BigDecimal("1299.50"), 15, 1, "Proteinas"));
        when(productoService.listarProductos(1, "whey", true)).thenReturn(lista);

        mockMvc.perform(get("/api/productos")
                        .param("categoriaId", "1")
                        .param("nombre", "whey")
                        .param("disponibles", "true"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idProducto").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Whey Protein"))
                .andExpect(jsonPath("$[0].categoriaNombre").value("Proteinas"));
    }

    @Test
    @DisplayName("GET /api/productos/{idProducto} devuelve 200 OK cuando existe")
    void obtenerPorIdDevuelve200() throws Exception {
        ProductoResponseDTO dto = new ProductoResponseDTO(
                1, "Whey Protein", "Proteina 2kg", new BigDecimal("1299.50"), 15, 1, "Proteinas");
        when(productoService.obtenerPorId(1)).thenReturn(dto);

        mockMvc.perform(get("/api/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idProducto").value(1))
                .andExpect(jsonPath("$.precio").value(1299.50));
    }

    @Test
    @DisplayName("GET /api/productos/{idProducto} devuelve 404 cuando no existe")
    void obtenerPorIdDevuelve404() throws Exception {
        when(productoService.obtenerPorId(99))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        mockMvc.perform(get("/api/productos/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/productos/categoria/{categoriaId} devuelve 200 OK")
    void listarPorCategoriaDevuelve200() throws Exception {
        List<ProductoResponseDTO> lista = List.of(
                new ProductoResponseDTO(2, "Creatina", "300g", new BigDecimal("499.00"), 10, 1, "Suplementos"));
        when(productoService.listarPorCategoria(1)).thenReturn(lista);

        mockMvc.perform(get("/api/productos/categoria/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Creatina"));
    }

    @Test
    @DisplayName("POST /api/productos devuelve 201 Created con el producto creado")
    void crearProductoDevuelve201() throws Exception {
        ProductoRequestDTO request = new ProductoRequestDTO(
                "Whey Protein", "Proteina 2kg", new BigDecimal("1299.50"), 15, 1);
        ProductoResponseDTO response = new ProductoResponseDTO(
                1, "Whey Protein", "Proteina 2kg", new BigDecimal("1299.50"), 15, 1, "Proteinas");
        when(productoService.crearProducto(any(ProductoRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idProducto").value(1))
                .andExpect(jsonPath("$.nombre").value("Whey Protein"));
    }

    @Test
    @DisplayName("PUT /api/productos/{idProducto} devuelve 200 OK con el producto actualizado")
    void actualizarProductoDevuelve200() throws Exception {
        ProductoRequestDTO request = new ProductoRequestDTO(
                "Whey Gold", "Proteina aislada", new BigDecimal("1499.00"), 20, 1);
        ProductoResponseDTO response = new ProductoResponseDTO(
                1, "Whey Gold", "Proteina aislada", new BigDecimal("1499.00"), 20, 1, "Proteinas");
        when(productoService.actualizarProducto(eq(1), any(ProductoRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put("/api/productos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Whey Gold"))
                .andExpect(jsonPath("$.stock").value(20));
    }

    @Test
    @DisplayName("PATCH /api/productos/{idProducto}/stock devuelve 200 OK")
    void actualizarStockDevuelve200() throws Exception {
        ProductoResponseDTO response = new ProductoResponseDTO(
                1, "Whey Gold", "Proteina aislada", new BigDecimal("1499.00"), 40, 1, "Proteinas");
        when(productoService.actualizarStock(1, 40)).thenReturn(response);

        mockMvc.perform(patch("/api/productos/1/stock").param("stock", "40"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(40));
    }

    @Test
    @DisplayName("DELETE /api/productos/{idProducto} devuelve 204 No Content")
    void eliminarProductoDevuelve204() throws Exception {
        doNothing().when(productoService).eliminarProducto(1);

        mockMvc.perform(delete("/api/productos/1"))
                .andExpect(status().isNoContent());

        verify(productoService).eliminarProducto(1);
    }

    @Test
    @DisplayName("DELETE /api/productos/{idProducto} devuelve 409 Conflict si tiene pedidos asociados")
    void eliminarProductoDevuelve409() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Producto con pedidos asociados"))
                .when(productoService).eliminarProducto(1);

        mockMvc.perform(delete("/api/productos/1"))
                .andExpect(status().isConflict());
    }
}
