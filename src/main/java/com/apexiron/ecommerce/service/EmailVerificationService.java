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

import com.apexiron.ecommerce.dto.AuthResponseDTO;
import com.apexiron.ecommerce.dto.MessageResponseDTO;
import com.apexiron.ecommerce.dto.ResendVerificationRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.dto.VerifyEmailRequestDTO;
import com.apexiron.ecommerce.model.EmailVerificationToken;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.EmailVerificationTokenRepository;
import com.apexiron.ecommerce.repository.UsuarioRepository;
import com.apexiron.ecommerce.security.JwtService;

// gestiona la verificacion de correo en nuevos registros mediante codigo temporal de 6 digitos
@Service
public class EmailVerificationService {

  private static final int MAX_INTENTOS = 5;
  private static final String MENSAJE_REENVIO_GENERICO =
      "Si el correo está pendiente de verificación, recibirás un nuevo código en los próximos minutos.";
  private static final String MENSAJE_CODIGO_INVALIDO =
      "El código de verificación es inválido o ha expirado. Solicita uno nuevo.";
  private static final String MENSAJE_YA_VERIFICADO =
      "Este correo ya fue verificado. Ya puedes iniciar sesión.";
  private static final String MENSAJE_COOLDOWN =
      "Por favor espera unos segundos antes de solicitar un nuevo código de verificación.";

  private final UsuarioRepository usuarioRepository;
  private final EmailVerificationTokenRepository tokenRepository;
  private final PasswordEncoder passwordEncoder;
  private final EmailService emailService;
  private final JwtService jwtService;
  private final SecureRandom secureRandom = new SecureRandom();
  private final int expirationMinutes;
  private final int cooldownSeconds;

  public EmailVerificationService(
      UsuarioRepository usuarioRepository,
      EmailVerificationTokenRepository tokenRepository,
      PasswordEncoder passwordEncoder,
      EmailService emailService,
      JwtService jwtService,
      @Value("${app.email-verification.expiration-minutes:15}") int expirationMinutes,
      @Value("${app.email-verification.cooldown-seconds:60}") int cooldownSeconds) {
    this.usuarioRepository = usuarioRepository;
    this.tokenRepository = tokenRepository;
    this.passwordEncoder = passwordEncoder;
    this.emailService = emailService;
    this.jwtService = jwtService;
    this.expirationMinutes = expirationMinutes;
    this.cooldownSeconds = cooldownSeconds;
  }

  @Transactional
  public void emitirCodigoParaUsuario(Usuario usuario) {
    LocalDateTime ahora = LocalDateTime.now();
    invalidarTokensPrevios(usuario.getId());

    String codigo = generarCodigoSeisDigitos();
    EmailVerificationToken nuevoToken = new EmailVerificationToken(
        usuario,
        passwordEncoder.encode(codigo),
        ahora.plusMinutes(expirationMinutes),
        ahora);
    tokenRepository.save(nuevoToken);

    emailService.enviarCodigoVerificacion(
        usuario.getCorreo(),
        usuario.getNombre(),
        codigo,
        expirationMinutes);
  }

  @Transactional
  public MessageResponseDTO reenviarCodigo(ResendVerificationRequestDTO request) {
    if (request == null || request.correo() == null || request.correo().isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El correo es obligatorio.");
    }

    String correoNormalizado = request.correo().trim().toLowerCase(Locale.ROOT);
    Optional<Usuario> usuarioOpt = usuarioRepository.findByCorreoIgnoreCase(correoNormalizado);
    if (usuarioOpt.isEmpty() || Boolean.TRUE.equals(usuarioOpt.get().getEmailVerificado())) {
      return new MessageResponseDTO(MENSAJE_REENVIO_GENERICO);
    }

    Usuario usuario = usuarioOpt.get();
    LocalDateTime ahora = LocalDateTime.now();

    Optional<EmailVerificationToken> ultimoActivo =
        tokenRepository.findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(usuario.getId());
    if (ultimoActivo.isPresent()
        && cooldownSeconds > 0
        && ultimoActivo.get().getFechaCreacion().plusSeconds(cooldownSeconds).isAfter(ahora)) {
      throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, MENSAJE_COOLDOWN);
    }

    emitirCodigoParaUsuario(usuario);
    return new MessageResponseDTO(MENSAJE_REENVIO_GENERICO);
  }

  // se desactiva el rollback en ResponseStatusException para persistir el conteo de intentos fallidos
  @Transactional(noRollbackFor = ResponseStatusException.class)
  public AuthResponseDTO verificarCorreo(VerifyEmailRequestDTO request) {
    if (request == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos de verificación son obligatorios.");
    }

    String correoNormalizado = request.correo().trim().toLowerCase(Locale.ROOT);
    String codigoLimpio = request.codigo().trim();

    Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correoNormalizado)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, MENSAJE_CODIGO_INVALIDO));

    if (Boolean.TRUE.equals(usuario.getEmailVerificado())) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MENSAJE_YA_VERIFICADO);
    }

    EmailVerificationToken token = tokenRepository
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

    token.setUsado(true);
    tokenRepository.save(token);

    usuario.setEmailVerificado(true);
    Usuario actualizado = usuarioRepository.save(usuario);

    String jwt = jwtService.generateToken(actualizado);
    return AuthResponseDTO.bearer(jwt, jwtService.getExpirationMs(), toResponseDTO(actualizado));
  }

  private void invalidarTokensPrevios(Integer usuarioId) {
    List<EmailVerificationToken> activosPrevios = tokenRepository.findByUsuario_IdAndUsadoFalse(usuarioId);
    if (activosPrevios.isEmpty()) {
      return;
    }
    for (EmailVerificationToken previo : activosPrevios) {
      previo.setUsado(true);
    }
    tokenRepository.saveAll(activosPrevios);
  }

  private String generarCodigoSeisDigitos() {
    return String.format("%06d", secureRandom.nextInt(1_000_000));
  }

  private UsuarioResponseDTO toResponseDTO(Usuario usuario) {
    return new UsuarioResponseDTO(
        usuario.getId(),
        usuario.getNombre(),
        usuario.getApellido(),
        usuario.getCorreo(),
        usuario.getTelefono(),
        usuario.getDireccion(),
        usuario.getIsAdmin());
  }
}
