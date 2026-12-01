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

import com.apexiron.ecommerce.dto.UsuarioRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.dto.UsuarioUpdateRequestDTO;
import com.apexiron.ecommerce.service.UsuarioService;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(UsuarioController.class)
@AutoConfigureMockMvc(addFilters = false)
class UsuarioControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private UsuarioService usuarioService;

  private UsuarioResponseDTO usuarioDto(Integer id, String nombre, String correo) {
    return new UsuarioResponseDTO(id, nombre, "Apellido", correo, "5512345678", "Av. Reforma 100", false);
  }

  @Test
  @DisplayName("GET /api/usuarios devuelve 200 OK con la lista de usuarios")
  void getUsuariosDevuelve200() throws Exception {
    when(usuarioService.getUsuarios()).thenReturn(List.of(
        usuarioDto(1, "Carlos", "carlos@apexiron.com"),
        usuarioDto(2, "Ana", "ana@apexiron.com")));

    mockMvc.perform(get("/api/usuarios"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(jsonPath("$[0].correo").value("carlos@apexiron.com"));
  }

  @Test
  @DisplayName("GET /api/usuarios/{id} devuelve 200 OK cuando existe y 404 cuando no existe")
  void getUsuarioByIdCasos() throws Exception {
    when(usuarioService.getUsuarioById(1)).thenReturn(usuarioDto(1, "Carlos", "carlos@apexiron.com"));

    mockMvc.perform(get("/api/usuarios/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.nombre").value("Carlos"));

    when(usuarioService.getUsuarioById(99))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));

    mockMvc.perform(get("/api/usuarios/99"))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("POST /api/usuarios devuelve 201 Created con contrasena que incluye simbolos especiales")
  void addUsuarioValidoDevuelve201() throws Exception {
    UsuarioRequestDTO request = new UsuarioRequestDTO(
        "Carlos", "Estrada", "carlos@apexiron.com", "ApexIron2026!", "5512345678", "Av. Reforma 100");
    when(usuarioService.addUsuario(any(UsuarioRequestDTO.class)))
        .thenReturn(usuarioDto(1, "Carlos", "carlos@apexiron.com"));

    mockMvc.perform(post("/api/usuarios")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.correo").value("carlos@apexiron.com"));
  }

  @Test
  @DisplayName("POST /api/usuarios devuelve 400 Bad Request si falla @Valid")
  void addUsuarioInvalidoDevuelve400() throws Exception {
    UsuarioRequestDTO invalido = new UsuarioRequestDTO(
        "", "Estrada", "correo-malo", "123", "5512", "");

    mockMvc.perform(post("/api/usuarios")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(invalido)))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("POST /api/usuarios devuelve 409 Conflict si el correo ya existe")
  void addUsuarioDuplicadoDevuelve409() throws Exception {
    UsuarioRequestDTO request = new UsuarioRequestDTO(
        "Carlos", "Estrada", "carlos@apexiron.com", "ApexIron2026!", "5512345678", "Av. Reforma 100");
    when(usuarioService.addUsuario(any(UsuarioRequestDTO.class)))
        .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado."));

    mockMvc.perform(post("/api/usuarios")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isConflict());
  }

  @Test
  @DisplayName("PUT /api/usuarios/{id} permite actualizar sin contrasena y rechaza datos invalidos")
  void updateUsuarioCasos() throws Exception {
    UsuarioUpdateRequestDTO request = new UsuarioUpdateRequestDTO(
        "Carlos Editado", "Estrada", "carlos@apexiron.com", null, "5599887766", "Nueva Dir 20");
    when(usuarioService.updateUsuario(eq(1), any(UsuarioUpdateRequestDTO.class)))
        .thenReturn(usuarioDto(1, "Carlos Editado", "carlos@apexiron.com"));

    mockMvc.perform(put("/api/usuarios/1")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nombre").value("Carlos Editado"));

    UsuarioUpdateRequestDTO claveInvalida = new UsuarioUpdateRequestDTO(
        "Carlos Editado", "Estrada", "carlos@apexiron.com", "corta1", "5599887766", "Nueva Dir 20");

    mockMvc.perform(put("/api/usuarios/1")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(claveInvalida)))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("DELETE /api/usuarios/{id} devuelve 204 cuando procede y 409 si tiene pedidos asociados")
  void deleteUsuarioCasos() throws Exception {
    doNothing().when(usuarioService).deleteUsuario(1);

    mockMvc.perform(delete("/api/usuarios/1"))
        .andExpect(status().isNoContent());

    verify(usuarioService).deleteUsuario(1);

    doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Tiene pedidos asociados"))
        .when(usuarioService).deleteUsuario(2);

    mockMvc.perform(delete("/api/usuarios/2"))
        .andExpect(status().isConflict());
  }
}
