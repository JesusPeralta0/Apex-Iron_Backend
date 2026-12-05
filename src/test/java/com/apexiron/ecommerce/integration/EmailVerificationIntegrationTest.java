package com.apexiron.ecommerce.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

import com.apexiron.ecommerce.model.EmailVerificationToken;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.EmailVerificationTokenRepository;
import com.apexiron.ecommerce.repository.UsuarioRepository;
import com.apexiron.ecommerce.service.EmailService;

@SpringBootTest
@AutoConfigureMockMvc
class EmailVerificationIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private UsuarioRepository usuarioRepository;

  @Autowired
  private EmailVerificationTokenRepository tokenRepository;

  @MockitoBean
  private EmailService emailService;

  @Test
  @DisplayName("Flujo completo de verificacion de correo: registro sin JWT, bloqueo 403 en login, cooldown 429 en reenvio, fallo de intento, verificacion 200 con JWT y bloqueo de reuso")
  void flujoCompletoVerificacionDeCorreo() throws Exception {
    String correo = "nuevo.verif@apexiron.com";

    // 1. Registro crea usuario sin verificar y dispara envio OTP via Resend
    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Valeria",
                  "apellido": "Rojas",
                  "correo": "%s",
                  "contrasena": "ClaveSegura2026!",
                  "telefono": "5512345678",
                  "direccion": "Av. Universidad 300"
                }
                """.formatted(correo)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.correo").value(correo))
        .andExpect(jsonPath("$.requiereVerificacion").value(true))
        .andExpect(jsonPath("$.token").doesNotExist());

    Usuario pendiente = usuarioRepository.findByCorreoIgnoreCase(correo).orElseThrow();
    assertFalse(pendiente.getEmailVerificado());

    ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
    verify(emailService).enviarCodigoVerificacion(eq(correo), eq("Valeria"), codigoCaptor.capture(), anyInt());
    String codigoReal = codigoCaptor.getValue();
    String codigoEquivocado = "000000".equals(codigoReal) ? "111111" : "000000";

    // 2. Login antes de verificar devuelve 403 Forbidden (si la contrasena coincide)
    mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "contrasena": "ClaveSegura2026!"
                }
                """.formatted(correo)))
        .andExpect(status().isForbidden());

    // 3. Reenvio inmediato dentro del cooldown devuelve 429 Too Many Requests
    mockMvc.perform(post("/api/auth/resend-verification")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s"
                }
                """.formatted(correo)))
        .andExpect(status().isTooManyRequests());

    // 4. Error de formato DTO (codigo corto) devuelve 400
    mockMvc.perform(post("/api/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "codigo": "123"
                }
                """.formatted(correo)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.codigo").isNotEmpty());

    // 5. Codigo equivocado devuelve 400 y persiste incremento de intentos
    mockMvc.perform(post("/api/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "codigo": "%s"
                }
                """.formatted(correo, codigoEquivocado)))
        .andExpect(status().isBadRequest());

    EmailVerificationToken tokenTrasFallo = tokenRepository
        .findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(pendiente.getId())
        .orElseThrow();
    assertEquals(1, tokenTrasFallo.getIntentos());

    // 6. Codigo valido verifica cuenta y devuelve 200 OK + JWT
    mockMvc.perform(post("/api/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "codigo": "%s"
                }
                """.formatted(correo, codigoReal)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").isNotEmpty())
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.usuario.correo").value(correo))
        .andExpect(jsonPath("$.usuario.isAdmin").value(false));

    Usuario verificado = usuarioRepository.findById(pendiente.getId()).orElseThrow();
    assertTrue(verificado.getEmailVerificado());

    // 7. Reusar codigo falla con 400
    mockMvc.perform(post("/api/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "codigo": "%s"
                }
                """.formatted(correo, codigoReal)))
        .andExpect(status().isBadRequest());

    // 8. Login tras verificacion devuelve 200 OK + JWT
    mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "contrasena": "ClaveSegura2026!"
                }
                """.formatted(correo)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").isNotEmpty());

    // Limpieza (valida borrado en cascada de email_verification_token)
    usuarioRepository.deleteById(pendiente.getId());
  }
}
