package com.apexiron.ecommerce.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.ProductoImagenesRequestDTO;
import com.apexiron.ecommerce.dto.ProductoRequestDTO;
import com.apexiron.ecommerce.dto.ProductoResponseDTO;
import com.apexiron.ecommerce.service.ImagenStorageService;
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

    @MockitoBean
    private ImagenStorageService imagenStorageService;

    private ProductoResponseDTO productoEjemplo(Integer id, String nombre, int stock) {
        return new ProductoResponseDTO(
                id,
                nombre,
                "Procesador 6 nucleos Zen 4",
                "Socket: AM5 | RAM: DDR5 | Solo PC de escritorio",
                new BigDecimal("3999.00"),
                stock,
                1,
                "Procesadores y Tarjetas Madre",
                "Componentes de alto rendimiento",
                "AMD",
                "Ryzen 5 7600",
                new BigDecimal("4.8"),
                List.of("/res/productos/ryzen-vf.png", "/res/productos/ryzen-vl.png"));
    }

    @Test
    @DisplayName("GET /api/productos devuelve 200 OK y reenvia filtros opcionales incluyendo q")
    void listarProductosDevuelve200() throws Exception {
        List<ProductoResponseDTO> lista = List.of(productoEjemplo(1, "Procesador AMD Ryzen 5 7600", 15));
        when(productoService.listarProductos(1, "ryzen", true)).thenReturn(lista);

        mockMvc.perform(get("/api/productos")
                        .param("categoriaId", "1")
                        .param("q", "ryzen")
                        .param("disponibles", "true"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idProducto").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Procesador AMD Ryzen 5 7600"))
                .andExpect(jsonPath("$[0].caracteristicasTecnicas").value("Socket: AM5 | RAM: DDR5 | Solo PC de escritorio"))
                .andExpect(jsonPath("$[0].categoriaNombre").value("Procesadores y Tarjetas Madre"))
                .andExpect(jsonPath("$[0].categoriaGrupo").value("Componentes de alto rendimiento"))
                .andExpect(jsonPath("$[0].marca").value("AMD"))
                .andExpect(jsonPath("$[0].modelo").value("Ryzen 5 7600"))
                .andExpect(jsonPath("$[0].calificacion").value(4.8))
                .andExpect(jsonPath("$[0].imagenes.length()").value(2));
    }

    @Test
    @DisplayName("GET /api/productos/{idProducto} devuelve 200 OK cuando existe")
    void obtenerPorIdDevuelve200() throws Exception {
        when(productoService.obtenerPorId(1)).thenReturn(productoEjemplo(1, "Procesador AMD Ryzen 5 7600", 15));

        mockMvc.perform(get("/api/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idProducto").value(1))
                .andExpect(jsonPath("$.precio").value(3999.00))
                .andExpect(jsonPath("$.imagenes[0]").value("/res/productos/ryzen-vf.png"));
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
        List<ProductoResponseDTO> lista = List.of(productoEjemplo(2, "Procesador AMD Ryzen 5 7600", 10));
        when(productoService.listarPorCategoria(1)).thenReturn(lista);

        mockMvc.perform(get("/api/productos/categoria/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].marca").value("AMD"));
    }

    @Test
    @DisplayName("POST /api/productos devuelve 201 Created con el producto creado")
    void crearProductoDevuelve201() throws Exception {
        ProductoRequestDTO request = new ProductoRequestDTO(
                "Procesador AMD Ryzen 5 7600",
                "Procesador 6 nucleos Zen 4",
                new BigDecimal("3999.00"),
                15,
                1,
                "AMD",
                "Ryzen 5 7600",
                new BigDecimal("4.8"),
                List.of("/res/productos/ryzen-vf.png"));
        ProductoResponseDTO response = productoEjemplo(1, "Procesador AMD Ryzen 5 7600", 15);
        when(productoService.crearProducto(any(ProductoRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idProducto").value(1))
                .andExpect(jsonPath("$.nombre").value("Procesador AMD Ryzen 5 7600"))
                .andExpect(jsonPath("$.marca").value("AMD"));
    }

    @Test
    @DisplayName("POST /api/productos/imagenes sube archivos multipart y devuelve 201 con urls")
    void subirImagenesDevuelve201() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "files", "foto.png", MediaType.IMAGE_PNG_VALUE, new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0, 0, 0, 0});
        when(imagenStorageService.guardarImagenesProducto(anyList()))
                .thenReturn(List.of("/uploads/productos/abc123.png"));

        mockMvc.perform(multipart("/api/productos/imagenes").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.urls.length()").value(1))
                .andExpect(jsonPath("$.urls[0]").value("/uploads/productos/abc123.png"));
    }

    @Test
    @DisplayName("PUT /api/productos/{idProducto} devuelve 200 OK con el producto actualizado")
    void actualizarProductoDevuelve200() throws Exception {
        ProductoRequestDTO request = new ProductoRequestDTO(
                "Ryzen 7 7800X3D", "8 nucleos", new BigDecimal("6999.00"), 20, 1,
                "AMD", "7800X3D", new BigDecimal("4.9"), List.of("/uploads/productos/r7.png"));
        ProductoResponseDTO response = productoEjemplo(1, "Ryzen 7 7800X3D", 20);
        when(productoService.actualizarProducto(eq(1), any(ProductoRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put("/api/productos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ryzen 7 7800X3D"))
                .andExpect(jsonPath("$.stock").value(20));
    }

    @Test
    @DisplayName("PUT /api/productos/{idProducto}/imagenes actualiza las imagenes del producto")
    void actualizarImagenesDevuelve200() throws Exception {
        ProductoImagenesRequestDTO request = new ProductoImagenesRequestDTO(
                List.of("/uploads/productos/nueva1.png", "/uploads/productos/nueva2.png"));
        ProductoResponseDTO response = new ProductoResponseDTO(
                1, "Ryzen 5", "Desc", new BigDecimal("3999.00"), 10, 1, "Procesadores",
                "Componentes de alto rendimiento", "AMD", "7600", new BigDecimal("4.8"),
                List.of("/uploads/productos/nueva1.png", "/uploads/productos/nueva2.png"));
        when(productoService.actualizarImagenes(eq(1), eq(request.getImagenes()))).thenReturn(response);

        mockMvc.perform(put("/api/productos/1/imagenes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagenes.length()").value(2))
                .andExpect(jsonPath("$.imagenes[0]").value("/uploads/productos/nueva1.png"));
    }

    @Test
    @DisplayName("PATCH /api/productos/{idProducto}/stock devuelve 200 OK")
    void actualizarStockDevuelve200() throws Exception {
        ProductoResponseDTO response = productoEjemplo(1, "Ryzen 5", 40);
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
