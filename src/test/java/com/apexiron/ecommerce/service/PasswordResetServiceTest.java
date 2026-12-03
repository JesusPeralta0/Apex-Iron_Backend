package com.apexiron.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.ForgotPasswordRequestDTO;
import com.apexiron.ecommerce.dto.MessageResponseDTO;
import com.apexiron.ecommerce.dto.ResetPasswordRequestDTO;
import com.apexiron.ecommerce.model.PasswordResetToken;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.PasswordResetTokenRepository;
import com.apexiron.ecommerce.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

  @Mock
  private UsuarioRepository usuarioRepository;

  @Mock
  private PasswordResetTokenRepository tokenRepository;

  @Mock
  private EmailService emailService;

  private PasswordEncoder passwordEncoder;
  private PasswordResetService passwordResetService;

  @BeforeEach
  void setUp() {
    passwordEncoder = new BCryptPasswordEncoder();
    passwordResetService = new PasswordResetService(
        usuarioRepository,
        tokenRepository,
        passwordEncoder,
        emailService,
        15,
        60);
  }

  private Usuario crearUsuario(Integer id, String correo) {
    Usuario u = new Usuario(
        "Carlos",
        "Estrada",
        correo,
        passwordEncoder.encode("ClaveOriginal1!"),
        "5512345678",
        "Av. Reforma 100");
    ReflectionTestUtils.setField(u, "id", id);
    return u;
  }

  @Test
  @DisplayName("solicitarRecuperacion devuelve mensaje generico sin enviar correo si el usuario no existe")
  void solicitarRecuperacionCorreoInexistente() {
    when(usuarioRepository.findByCorreoIgnoreCase("noexiste@apexiron.com")).thenReturn(Optional.empty());

    MessageResponseDTO response = passwordResetService.solicitarRecuperacion(
        new ForgotPasswordRequestDTO("  NoExiste@ApexIron.com  "));

    assertTrue(response.message().contains("Si el correo está registrado"));
    verifyNoInteractions(emailService);
    verify(tokenRepository, never()).save(any());
  }

  @Test
  @DisplayName("solicitarRecuperacion invalida tokens previos, guarda hash BCrypt del codigo de 6 digitos y envia correo")
  void solicitarRecuperacionExitoso() {
    Usuario usuario = crearUsuario(1, "carlos@apexiron.com");
    PasswordResetToken anterior = new PasswordResetToken(
        usuario,
        passwordEncoder.encode("111111"),
        LocalDateTime.now().plusMinutes(5),
        LocalDateTime.now().minusMinutes(5));

    when(usuarioRepository.findByCorreoIgnoreCase("carlos@apexiron.com")).thenReturn(Optional.of(usuario));
    when(tokenRepository.findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(1))
        .thenReturn(Optional.of(anterior));
    when(tokenRepository.findByUsuario_IdAndUsadoFalse(1)).thenReturn(List.of(anterior));

    MessageResponseDTO response = passwordResetService.solicitarRecuperacion(
        new ForgotPasswordRequestDTO("Carlos@ApexIron.com"));

    assertTrue(response.message().contains("Si el correo está registrado"));
    assertTrue(anterior.getUsado());

    ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
    verify(tokenRepository).save(tokenCaptor.capture());

    ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
    verify(emailService).enviarCodigoRecuperacion(
        eq("carlos@apexiron.com"), eq("Carlos"), codigoCaptor.capture(), eq(15));

    String codigoEnviado = codigoCaptor.getValue();
    assertTrue(codigoEnviado.matches("^\\d{6}$"));
    assertNotEquals(codigoEnviado, tokenCaptor.getValue().getCodigoHash());
    assertTrue(passwordEncoder.matches(codigoEnviado, tokenCaptor.getValue().getCodigoHash()));
    assertFalse(tokenCaptor.getValue().getUsado());
  }

  @Test
  @DisplayName("solicitarRecuperacion respeta el cooldown para evitar spam de correos")
  void solicitarRecuperacionRespetaCooldown() {
    Usuario usuario = crearUsuario(1, "carlos@apexiron.com");
    PasswordResetToken reciente = new PasswordResetToken(
        usuario,
        passwordEncoder.encode("222222"),
        LocalDateTime.now().plusMinutes(14),
        LocalDateTime.now().minusSeconds(10));

    when(usuarioRepository.findByCorreoIgnoreCase("carlos@apexiron.com")).thenReturn(Optional.of(usuario));
    when(tokenRepository.findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(1))
        .thenReturn(Optional.of(reciente));

    MessageResponseDTO response = passwordResetService.solicitarRecuperacion(
        new ForgotPasswordRequestDTO("carlos@apexiron.com"));

    assertTrue(response.message().contains("Si el correo está registrado"));
    verifyNoInteractions(emailService);
    verify(tokenRepository, never()).save(any());
  }

  @Test
  @DisplayName("restablecerContrasena actualiza contrasena con BCrypt e invalida el token cuando el codigo coincide")
  void restablecerContrasenaExitoso() {
    Usuario usuario = crearUsuario(1, "carlos@apexiron.com");
    PasswordResetToken token = new PasswordResetToken(
        usuario,
        passwordEncoder.encode("482910"),
        LocalDateTime.now().plusMinutes(10),
        LocalDateTime.now().minusMinutes(1));

    when(usuarioRepository.findByCorreoIgnoreCase("carlos@apexiron.com")).thenReturn(Optional.of(usuario));
    when(tokenRepository.findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(1))
        .thenReturn(Optional.of(token));

    MessageResponseDTO response = passwordResetService.restablecerContrasena(
        new ResetPasswordRequestDTO("carlos@apexiron.com", "482910", "NuevaClave2026!"));

    assertTrue(response.message().contains("restablecida correctamente"));
    assertTrue(token.getUsado());
    assertTrue(passwordEncoder.matches("NuevaClave2026!", usuario.getContrasena()));
    verify(usuarioRepository).save(usuario);
    verify(tokenRepository).save(token);
  }

  @Test
  @DisplayName("restablecerContrasena incrementa intentos fallidos e invalida el token al llegar a 5 intentos")
  void restablecerContrasenaBloqueaTrasCincoIntentos() {
    Usuario usuario = crearUsuario(1, "carlos@apexiron.com");
    PasswordResetToken token = new PasswordResetToken(
        usuario,
        passwordEncoder.encode("482910"),
        LocalDateTime.now().plusMinutes(10),
        LocalDateTime.now().minusMinutes(1));
    token.setIntentos(4);

    when(usuarioRepository.findByCorreoIgnoreCase("carlos@apexiron.com")).thenReturn(Optional.of(usuario));
    when(tokenRepository.findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(1))
        .thenReturn(Optional.of(token));

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> passwordResetService.restablecerContrasena(
            new ResetPasswordRequestDTO("carlos@apexiron.com", "000000", "NuevaClave2026!")));

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    assertEquals(5, token.getIntentos());
    assertTrue(token.getUsado());
    verify(tokenRepository).save(token);
    verify(usuarioRepository, never()).save(any());
  }

  @Test
  @DisplayName("restablecerContrasena rechaza codigos expirados y los marca como usados")
  void restablecerContrasenaRechazaExpirado() {
    Usuario usuario = crearUsuario(1, "carlos@apexiron.com");
    PasswordResetToken expirado = new PasswordResetToken(
        usuario,
        passwordEncoder.encode("482910"),
        LocalDateTime.now().minusMinutes(1),
        LocalDateTime.now().minusMinutes(16));

    when(usuarioRepository.findByCorreoIgnoreCase("carlos@apexiron.com")).thenReturn(Optional.of(usuario));
    when(tokenRepository.findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(1))
        .thenReturn(Optional.of(expirado));

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> passwordResetService.restablecerContrasena(
            new ResetPasswordRequestDTO("carlos@apexiron.com", "482910", "NuevaClave2026!")));

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    assertTrue(expirado.getUsado());
    verify(tokenRepository).save(expirado);
    verify(usuarioRepository, never()).save(any());
  }
}
