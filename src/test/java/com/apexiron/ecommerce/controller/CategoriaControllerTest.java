package com.apexiron.ecommerce.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import com.apexiron.ecommerce.dto.CategoriaRequestDTO;
import com.apexiron.ecommerce.dto.CategoriaResponseDTO;
import com.apexiron.ecommerce.service.CategoriaService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(CategoriaController.class)
@AutoConfigureMockMvc(addFilters = false)
class CategoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CategoriaService categoriaService;

    private CategoriaResponseDTO nuevaCategoria(Integer id, String nombre) {
        return new CategoriaResponseDTO(id, "Equipamiento", nombre, "Descripción de " + nombre);
    }

    @Test
    @DisplayName("GET /api/categorias devuelve 200 OK con la lista de categorias")
    void listar_devuelveCategorias() throws Exception {
        when(categoriaService.obtenerTodos()).thenReturn(List.of(
                nuevaCategoria(1, "Pesas"), nuevaCategoria(2, "Cardio")));

        mockMvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].idCategoria").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Pesas"));
    }

    @Test
    @DisplayName("GET /api/categorias/{idCategoria} devuelve 200 OK cuando existe")
    void obtener_idExistente_devuelve200() throws Exception {
        when(categoriaService.obtenerPorId(1)).thenReturn(nuevaCategoria(1, "Pesas"));

        mockMvc.perform(get("/api/categorias/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idCategoria").value(1))
                .andExpect(jsonPath("$.nombre").value("Pesas"));
    }

    @Test
    @DisplayName("GET /api/categorias/{idCategoria} devuelve 404 cuando no existe")
    void obtener_idInexistente_devuelve404() throws Exception {
        when(categoriaService.obtenerPorId(99))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria no encontrada"));

        mockMvc.perform(get("/api/categorias/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/categorias/tipo/{categoria} devuelve 200 OK con las categorias del tipo")
    void listarPorTipo_devuelve200() throws Exception {
        when(categoriaService.obtenerPorCategoria("Equipamiento")).thenReturn(List.of(
                nuevaCategoria(1, "Pesas")));

        mockMvc.perform(get("/api/categorias/tipo/Equipamiento"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].categoria").value("Equipamiento"));
    }

    @Test
    @DisplayName("POST /api/categorias devuelve 201 Created con la categoria creada")
    void crear_devuelve201() throws Exception {
        CategoriaRequestDTO request = new CategoriaRequestDTO("Equipamiento", "Pesas", "Descripción de Pesas");
        CategoriaResponseDTO guardada = nuevaCategoria(1, "Pesas");
        when(categoriaService.crear(any(CategoriaRequestDTO.class))).thenReturn(guardada);

        mockMvc.perform(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idCategoria").value(1))
                .andExpect(jsonPath("$.nombre").value("Pesas"));
    }

    @Test
    @DisplayName("POST /api/categorias devuelve 400 Bad Request si los datos son invalidos")
    void crear_datosInvalidos_devuelve400() throws Exception {
        CategoriaRequestDTO request = new CategoriaRequestDTO("", "", "");
        when(categoriaService.crear(any(CategoriaRequestDTO.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo categoria es obligatorio"));

        mockMvc.perform(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /api/categorias/{idCategoria} devuelve 200 OK cuando existe")
    void actualizar_idExistente_devuelve200() throws Exception {
        CategoriaRequestDTO request = new CategoriaRequestDTO("Equipamiento", "Mancuernas", "Descripción de Mancuernas");
        CategoriaResponseDTO actualizada = nuevaCategoria(1, "Mancuernas");
        when(categoriaService.actualizar(eq(1), any(CategoriaRequestDTO.class))).thenReturn(actualizada);

        mockMvc.perform(put("/api/categorias/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Mancuernas"));
    }

    @Test
    @DisplayName("PUT /api/categorias/{idCategoria} devuelve 404 cuando no existe")
    void actualizar_idInexistente_devuelve404() throws Exception {
        when(categoriaService.actualizar(eq(99), any(CategoriaRequestDTO.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria no encontrada"));

        mockMvc.perform(put("/api/categorias/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoria\":\"X\",\"nombre\":\"X\",\"descripcion\":\"X\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /api/categorias/{idCategoria} devuelve 204 No Content cuando existe")
    void eliminar_idExistente_devuelve204() throws Exception {
        doNothing().when(categoriaService).eliminar(1);

        mockMvc.perform(delete("/api/categorias/1"))
                .andExpect(status().isNoContent());

        verify(categoriaService).eliminar(1);
    }

    @Test
    @DisplayName("DELETE /api/categorias/{idCategoria} devuelve 404 cuando no existe")
    void eliminar_idInexistente_devuelve404() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria no encontrada"))
                .when(categoriaService).eliminar(99);

        mockMvc.perform(delete("/api/categorias/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /api/categorias/{idCategoria} devuelve 409 Conflict si tiene productos asociados")
    void eliminar_categoriaConProductos_devuelve409() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Categoria con productos asociados"))
                .when(categoriaService).eliminar(1);

        mockMvc.perform(delete("/api/categorias/1"))
                .andExpect(status().isConflict());
    }
}
