package com.apexiron.ecommerce.controller;

import com.apexiron.ecommerce.model.Categoria;
import com.apexiron.ecommerce.service.CategoriaService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CategoriaController.class)
class CategoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CategoriaService categoriaService;

    private Categoria nuevaCategoria(Integer id, String nombre) {
        Categoria c = new Categoria("Equipamiento", nombre, "Descripción de " + nombre);
        ReflectionTestUtils.setField(c, "idCategoria", id);
        return c;
    }

    @Test
    void listar_devuelveCategorias() throws Exception {
        when(categoriaService.listar()).thenReturn(List.of(
                nuevaCategoria(1, "Pesas"), nuevaCategoria(2, "Cardio")));

        mockMvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nombre").value("Pesas"));
    }

    @Test
    void obtener_idExistente_devuelve200() throws Exception {
        when(categoriaService.buscarPorId(1)).thenReturn(Optional.of(nuevaCategoria(1, "Pesas")));

        mockMvc.perform(get("/api/categorias/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Pesas"));
    }

    @Test
    void obtener_idInexistente_devuelve404() throws Exception {
        when(categoriaService.buscarPorId(99)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/categorias/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void crear_devuelve201() throws Exception {
        Categoria guardada = nuevaCategoria(1, "Pesas");
        when(categoriaService.crear(any(Categoria.class))).thenReturn(guardada);

        mockMvc.perform(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(guardada)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Pesas"));
    }

    @Test
    void actualizar_idExistente_devuelve200() throws Exception {
        Categoria actualizada = nuevaCategoria(1, "Mancuernas");
        when(categoriaService.actualizar(eq(1), any(Categoria.class))).thenReturn(Optional.of(actualizada));

        mockMvc.perform(put("/api/categorias/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(actualizada)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Mancuernas"));
    }

    @Test
    void actualizar_idInexistente_devuelve404() throws Exception {
        when(categoriaService.actualizar(eq(99), any(Categoria.class))).thenReturn(Optional.empty());

        mockMvc.perform(put("/api/categorias/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoria\":\"X\",\"nombre\":\"X\",\"descripcion\":\"X\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void eliminar_idExistente_devuelve204() throws Exception {
        when(categoriaService.eliminar(1)).thenReturn(true);

        mockMvc.perform(delete("/api/categorias/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void eliminar_idInexistente_devuelve404() throws Exception {
        when(categoriaService.eliminar(99)).thenReturn(false);

        mockMvc.perform(delete("/api/categorias/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void eliminar_categoriaConProductos_devuelve409() throws Exception {
        when(categoriaService.eliminar(1)).thenThrow(new ResponseStatusException(HttpStatus.CONFLICT));

        mockMvc.perform(delete("/api/categorias/1"))
                .andExpect(status().isConflict());
    }
}