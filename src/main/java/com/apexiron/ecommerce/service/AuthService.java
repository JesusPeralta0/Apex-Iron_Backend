package com.apexiron.ecommerce.service;

import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.AuthResponseDTO;
import com.apexiron.ecommerce.dto.LoginRequestDTO;
import com.apexiron.ecommerce.dto.RegisterResponseDTO;
import com.apexiron.ecommerce.dto.UsuarioRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.UsuarioRepository;
import com.apexiron.ecommerce.security.AuthenticatedUser;
import com.apexiron.ecommerce.security.JwtService;
import com.apexiron.ecommerce.security.SecurityUtils;

// se creo este servicio para gestionar el registro, inicio de sesion y consulta del usuario autenticado con contrasenas cifradas
@Service
@Transactional
public class AuthService {

  private static final String MENSAJE_REGISTRO_VERIFICACION =
      "Registro exitoso. Te enviamos un código de verificación de 6 dígitos a tu correo.";
  private static final String MENSAJE_CORREO_NO_VERIFICADO =
      "Tu correo aún no ha sido verificado. Revisa tu bandeja o solicita un nuevo código de verificación.";

  private final UsuarioRepository usuarioRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final EmailVerificationService emailVerificationService;

  public AuthService(
      UsuarioRepository usuarioRepository,
      PasswordEncoder passwordEncoder,
      JwtService jwtService,
      EmailVerificationService emailVerificationService) {
    this.usuarioRepository = usuarioRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.emailVerificationService = emailVerificationService;
  }

  public RegisterResponseDTO register(UsuarioRequestDTO input) {
    if (input == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Los datos del usuario son obligatorios.");
    }

    String correoNormalizado = input.correo().trim().toLowerCase();
    Optional<Usuario> existente = usuarioRepository.findByCorreoIgnoreCase(correoNormalizado);
    if (existente.isPresent()) {
      String mensajeConflicto = Boolean.FALSE.equals(existente.get().getEmailVerificado())
          ? "Este correo ya está registrado pero pendiente de verificación. Revisa tu correo o solicita un nuevo código."
          : "El correo ya está registrado.";
      throw new ResponseStatusException(HttpStatus.CONFLICT, mensajeConflicto);
    }

    try {
      Usuario usuario = new Usuario();
      usuario.setNombre(input.nombre().trim());
      usuario.setApellido(input.apellido().trim());
      usuario.setCorreo(correoNormalizado);
      usuario.setContrasena(passwordEncoder.encode(input.contrasena()));
      usuario.setTelefono(input.telefono().trim());
      usuario.setDireccion(input.direccion().trim());
      // se fijo el rol administrador en falso porque ese privilegio solo puede otorgarse mediante consulta directa en base de datos
      usuario.setIsAdmin(false);
      usuario.setEmailVerificado(false);

      Usuario guardado = usuarioRepository.save(usuario);
      emailVerificationService.emitirCodigoParaUsuario(guardado);

      return new RegisterResponseDTO(MENSAJE_REGISTRO_VERIFICACION, guardado.getCorreo(), true);
    } catch (DataIntegrityViolationException e) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "No fue posible registrar el usuario debido a una restricción de integridad.",
          e);
    }
  }

  @Transactional(readOnly = true)
  public AuthResponseDTO login(LoginRequestDTO input) {
    if (input == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Las credenciales son obligatorias.");
    }

    String correoNormalizado = input.correo().trim().toLowerCase();
    Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correoNormalizado)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.UNAUTHORIZED,
            "Credenciales inválidas."));

    if (!passwordEncoder.matches(input.contrasena(), usuario.getContrasena())) {
      throw new ResponseStatusException(
          HttpStatus.UNAUTHORIZED,
          "Credenciales inválidas.");
    }

    if (Boolean.FALSE.equals(usuario.getEmailVerificado())) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN,
          MENSAJE_CORREO_NO_VERIFICADO);
    }

    String token = jwtService.generateToken(usuario);
    return AuthResponseDTO.bearer(token, jwtService.getExpirationMs(), toResponseDTO(usuario));
  }

  @Transactional(readOnly = true)
  public UsuarioResponseDTO me() {
    AuthenticatedUser currentUser = SecurityUtils.requireAuthenticatedUser();
    Usuario usuario = usuarioRepository.findById(currentUser.id())
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Usuario no encontrado."));

    return toResponseDTO(usuario);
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
