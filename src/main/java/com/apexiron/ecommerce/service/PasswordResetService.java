package com.apexiron.ecommerce.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.ForgotPasswordRequestDTO;
import com.apexiron.ecommerce.dto.MessageResponseDTO;
import com.apexiron.ecommerce.dto.ResetPasswordRequestDTO;
import com.apexiron.ecommerce.model.PasswordResetToken;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.PasswordResetTokenRepository;
import com.apexiron.ecommerce.repository.UsuarioRepository;

// gestiona el flujo seguro de recuperacion de contrasena mediante codigo temporal de 6 digitos
@Service
public class PasswordResetService {

  private static final int MAX_INTENTOS = 5;
  private static final String MENSAJE_SOLICITUD_GENERICO =
      "Si el correo está registrado, recibirás un código de verificación en los próximos minutos.";
  private static final String MENSAJE_CODIGO_INVALIDO =
      "El código de recuperación es inválido o ha expirado. Solicita uno nuevo.";
  private static final String MENSAJE_RESTABLECIDO =
      "Tu contraseña ha sido restablecida correctamente. Ya puedes iniciar sesión.";

  private final UsuarioRepository usuarioRepository;
  private final PasswordResetTokenRepository tokenRepository;
  private final PasswordEncoder passwordEncoder;
  private final EmailService emailService;
  private final SecureRandom secureRandom = new SecureRandom();
  private final int expirationMinutes;
  private final int cooldownSeconds;

  public PasswordResetService(
      UsuarioRepository usuarioRepository,
      PasswordResetTokenRepository tokenRepository,
      PasswordEncoder passwordEncoder,
      EmailService emailService,
      @Value("${app.password-reset.expiration-minutes:15}") int expirationMinutes,
      @Value("${app.password-reset.cooldown-seconds:60}") int cooldownSeconds) {
    this.usuarioRepository = usuarioRepository;
    this.tokenRepository = tokenRepository;
    this.passwordEncoder = passwordEncoder;
    this.emailService = emailService;
    this.expirationMinutes = expirationMinutes;
    this.cooldownSeconds = cooldownSeconds;
  }

  @Transactional
  public MessageResponseDTO solicitarRecuperacion(ForgotPasswordRequestDTO request) {
    if (request == null || request.correo() == null || request.correo().isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El correo es obligatorio.");
    }

    String correoNormalizado = request.correo().trim().toLowerCase(Locale.ROOT);
    Optional<Usuario> usuarioOpt = usuarioRepository.findByCorreoIgnoreCase(correoNormalizado);
    if (usuarioOpt.isEmpty()) {
      // se responde siempre con el mismo mensaje para no filtrar correos registrados
      return new MessageResponseDTO(MENSAJE_SOLICITUD_GENERICO);
    }

    Usuario usuario = usuarioOpt.get();
    LocalDateTime ahora = LocalDateTime.now();

    // evita spam de correos respetando una ventana minima entre solicitudes
    Optional<PasswordResetToken> ultimoActivo =
        tokenRepository.findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(usuario.getId());
    if (ultimoActivo.isPresent()
        && cooldownSeconds > 0
        && ultimoActivo.get().getFechaCreacion().plusSeconds(cooldownSeconds).isAfter(ahora)) {
      return new MessageResponseDTO(MENSAJE_SOLICITUD_GENERICO);
    }

    // invalida codigos previos sin usar antes de emitir uno nuevo
    List<PasswordResetToken> activosPrevios = tokenRepository.findByUsuario_IdAndUsadoFalse(usuario.getId());
    for (PasswordResetToken previo : activosPrevios) {
      previo.setUsado(true);
    }
    if (!activosPrevios.isEmpty()) {
      tokenRepository.saveAll(activosPrevios);
    }

    String codigo = generarCodigoSeisDigitos();
    PasswordResetToken nuevoToken = new PasswordResetToken(
        usuario,
        passwordEncoder.encode(codigo),
        ahora.plusMinutes(expirationMinutes),
        ahora);
    tokenRepository.save(nuevoToken);

    emailService.enviarCodigoRecuperacion(
        usuario.getCorreo(),
        usuario.getNombre(),
        codigo,
        expirationMinutes);

    return new MessageResponseDTO(MENSAJE_SOLICITUD_GENERICO);
  }

  // se desactiva el rollback en ResponseStatusException para persistir el conteo de intentos fallidos
  @Transactional(noRollbackFor = ResponseStatusException.class)
  public MessageResponseDTO restablecerContrasena(ResetPasswordRequestDTO request) {
    if (request == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos de recuperación son obligatorios.");
    }

    String correoNormalizado = request.correo().trim().toLowerCase(Locale.ROOT);
    String codigoLimpio = request.codigo().trim();

    Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correoNormalizado)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, MENSAJE_CODIGO_INVALIDO));

    PasswordResetToken token = tokenRepository
        .findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(usuario.getId())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, MENSAJE_CODIGO_INVALIDO));

    LocalDateTime ahora = LocalDateTime.now();
    if (ahora.isAfter(token.getFechaExpiracion()) || token.getIntentos() >= MAX_INTENTOS) {
      token.setUsado(true);
      tokenRepository.save(token);
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MENSAJE_CODIGO_INVALIDO);
    }

    if (!passwordEncoder.matches(codigoLimpio, token.getCodigoHash())) {
      int nuevosIntentos = token.getIntentos() + 1;
      token.setIntentos(nuevosIntentos);
      if (nuevosIntentos >= MAX_INTENTOS) {
        token.setUsado(true);
      }
      tokenRepository.save(token);
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MENSAJE_CODIGO_INVALIDO);
    }

    usuario.setContrasena(passwordEncoder.encode(request.nuevaContrasena()));
    usuario.setEmailVerificado(true);
    usuarioRepository.save(usuario);

    token.setUsado(true);
    tokenRepository.save(token);

    return new MessageResponseDTO(MENSAJE_RESTABLECIDO);
  }

  private String generarCodigoSeisDigitos() {
    return String.format("%06d", secureRandom.nextInt(1_000_000));
  }
}
