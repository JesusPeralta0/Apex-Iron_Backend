package com.apexiron.ecommerce.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class GlobalExceptionHandlerTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private GlobalExceptionHandler handler;

  @Test
  @DisplayName("Validacion @Valid fallida devuelve 400 con estructura ApiErrorResponse y detalle por campo")
  void validacionFallidaDevuelve400ConCampos() throws Exception {
    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "",
                  "apellido": "Estrada",
                  "correo": "correo-invalido",
                  "contrasena": "123",
                  "telefono": "5512",
                  "direccion": ""
                }
                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.error").value("Bad Request"))
        .andExpect(jsonPath("$.path").value("/api/auth/register"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.errors.nombre").isNotEmpty())
        .andExpect(jsonPath("$.errors.correo").isNotEmpty())
        .andExpect(jsonPath("$.errors.contrasena").isNotEmpty())
        .andExpect(jsonPath("$.errors.telefono").isNotEmpty());
  }

  @Test
  @DisplayName("JSON mal formado devuelve 400 con mensaje claro")
  void jsonMalFormadoDevuelve400() throws Exception {
    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{ json roto"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("El cuerpo de la petición JSON es inválido o está mal formado."))
        .andExpect(jsonPath("$.path").value("/api/auth/register"));
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("Parametro de ruta con tipo invalido y parametro obligatorio faltante devuelven 400")
  void tipoInvalidoYParametroFaltanteDevuelven400() throws Exception {
    mockMvc.perform(get("/api/productos/abc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.path").value("/api/productos/abc"));

    mockMvc.perform(patch("/api/productos/1/stock"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("Falta el parámetro obligatorio 'stock'."));
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("Recurso no encontrado devuelve 404 y metodo no permitido devuelve 405")
  void recursoInexistente404YMetodoNoPermitido405() throws Exception {
    mockMvc.perform(get("/api/usuarios/999999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.error").value("Not Found"))
        .andExpect(jsonPath("$.message").value("Usuario no encontrado."))
        .andExpect(jsonPath("$.path").value("/api/usuarios/999999"));

    mockMvc.perform(delete("/api/health"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.status").value(405))
        .andExpect(jsonPath("$.error").value("Method Not Allowed"))
        .andExpect(jsonPath("$.path").value("/api/health"));
  }

  @Test
  @DisplayName("Errores de integridad devuelven 409, argumentos invalidos 400 y fallos inesperados 500")
  void erroresIntegridadArgumentoEInesperado() {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/prueba");

    ResponseEntity<ApiErrorResponse> conflict =
        handler.handleDataIntegrity(new DataIntegrityViolationException("fk"), request);
    assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
    assertNotNull(conflict.getBody());
    assertEquals(409, conflict.getBody().status());

    ResponseEntity<ApiErrorResponse> badRequest =
        handler.handleIllegalArgument(new IllegalArgumentException("Dato invalido"), request);
    assertEquals(HttpStatus.BAD_REQUEST, badRequest.getStatusCode());
    assertNotNull(badRequest.getBody());
    assertEquals("Dato invalido", badRequest.getBody().message());

    ResponseEntity<ApiErrorResponse> serverError =
        handler.handleUnexpected(new RuntimeException("detalle interno secreto"), request);
    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, serverError.getStatusCode());
    assertNotNull(serverError.getBody());
    assertEquals(500, serverError.getBody().status());
    assertEquals("Ocurrió un error interno inesperado en el servidor.", serverError.getBody().message());
  }
}
