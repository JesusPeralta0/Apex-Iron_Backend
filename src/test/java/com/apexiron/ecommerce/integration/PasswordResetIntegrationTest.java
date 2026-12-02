package com.apexiron.ecommerce.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.apexiron.ecommerce.model.PasswordResetToken;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.PasswordResetTokenRepository;
import com.apexiron.ecommerce.repository.UsuarioRepository;
import com.apexiron.ecommerce.service.EmailService;

@SpringBootTest
@AutoConfigureMockMvc
class PasswordResetIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private UsuarioRepository usuarioRepository;

  @Autowired
  private PasswordResetTokenRepository tokenRepository;

  @MockitoBean
  private EmailService emailService;

  @Test
  @DisplayName("Flujo completo de recuperacion: solicitar codigo, fallar intento, restablecer, invalidar reuso y hacer login con nueva clave")
  void flujoCompletoRecuperacionDeContrasena() throws Exception {
    String correo = "recuperar.flujo@apexiron.com";

    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Sofia",
                  "apellido": "Martinez",
                  "correo": "%s",
                  "contrasena": "ClaveInicial2026!",
                  "telefono": "5512345678",
                  "direccion": "Av. Insurgentes 500"
                }
                """.formatted(correo)))
        .andExpect(status().isCreated());

    // 1. Solicitar codigo de recuperacion sin token JWT (ruta publica)
    mockMvc.perform(post("/api/auth/forgot-password")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s"
                }
                """.formatted(correo)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").isNotEmpty());

    ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
    verify(emailService).enviarCodigoRecuperacion(eq(correo), eq("Sofia"), codigoCaptor.capture(), anyInt());
    String codigoReal = codigoCaptor.getValue();
    String codigoEquivocado = "000000".equals(codigoReal) ? "111111" : "000000";

    // 2. Validar errores de formato de DTO (codigo corto y contrasena debil)
    mockMvc.perform(post("/api/auth/reset-password")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "codigo": "123",
                  "nuevaContrasena": "debil"
                }
                """.formatted(correo)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.codigo").isNotEmpty())
        .andExpect(jsonPath("$.errors.nuevaContrasena").isNotEmpty());

    // 3. Codigo equivocado devuelve 400 y persiste el incremento de intentos
    mockMvc.perform(post("/api/auth/reset-password")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "codigo": "%s",
                  "nuevaContrasena": "NuevaClave2026!"
                }
                """.formatted(correo, codigoEquivocado)))
        .andExpect(status().isBadRequest());

    Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo).orElseThrow();
    PasswordResetToken tokenTrasFallo = tokenRepository
        .findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(usuario.getId())
        .orElseThrow();
    assertEquals(1, tokenTrasFallo.getIntentos());

    // 4. Codigo real restablece la contrasena exitosamente
    mockMvc.perform(post("/api/auth/reset-password")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "codigo": "%s",
                  "nuevaContrasena": "NuevaClave2026!"
                }
                """.formatted(correo, codigoReal)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").isNotEmpty());

    // 5. Reutilizar el mismo codigo falla porque ya fue marcado como usado
    mockMvc.perform(post("/api/auth/reset-password")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "codigo": "%s",
                  "nuevaContrasena": "OtraClave2026!"
                }
                """.formatted(correo, codigoReal)))
        .andExpect(status().isBadRequest());

    // 6. Login con contrasena vieja devuelve 401; con la nueva devuelve 200 + JWT
    mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "contrasena": "ClaveInicial2026!"
                }
                """.formatted(correo)))
        .andExpect(status().isUnauthorized());

    mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "contrasena": "NuevaClave2026!"
                }
                """.formatted(correo)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").isNotEmpty());

    // Limpieza (valida ademas que el borrado de usuario elimina en cascada sus tokens)
    usuarioRepository.deleteById(usuario.getId());
  }
}
