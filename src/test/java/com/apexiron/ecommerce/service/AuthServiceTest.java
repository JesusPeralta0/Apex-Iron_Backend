package com.apexiron.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.AuthResponseDTO;
import com.apexiron.ecommerce.dto.LoginRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.UsuarioRepository;
import com.apexiron.ecommerce.security.AuthenticatedUser;
import com.apexiron.ecommerce.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock
  private UsuarioRepository usuarioRepository;

  @Mock
  private PasswordEncoder passwordEncoder;

  @Mock
  private JwtService jwtService;

  @InjectMocks
  private AuthService authService;

  @AfterEach
  void cleanSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("register cifra contrasena con BCrypt, fija isAdmin en false y devuelve JWT")
  void registerExitoso() {
    UsuarioRequestDTO request = new UsuarioRequestDTO(
        "  Ana ", " Lopez ", "  ANA@ApexIron.com ", "ApexIron2026!", "5512345678", " Av. Sur 10 ");

    when(usuarioRepository.existsByCorreoIgnoreCase("ana@apexiron.com")).thenReturn(false);
    when(passwordEncoder.encode("ApexIron2026!")).thenReturn("$2a$10$hashAna");
    when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
      Usuario u = inv.getArgument(0);
      asignarId(u, 15);
      return u;
    });
    when(jwtService.generateToken(any(Usuario.class))).thenReturn("jwt-ana");
    when(jwtService.getExpirationMs()).thenReturn(3600000L);

    AuthResponseDTO response = authService.register(request);

    ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
    verify(usuarioRepository).save(captor.capture());
    assertEquals("$2a$10$hashAna", captor.getValue().getContrasena());
    assertFalse(captor.getValue().getIsAdmin());
    assertEquals("ana@apexiron.com", captor.getValue().getCorreo());

    assertEquals("jwt-ana", response.token());
    assertEquals("Bearer", response.tokenType());
    assertEquals(15, response.usuario().id());
    assertFalse(response.usuario().isAdmin());
  }

  @Test
  @DisplayName("register lanza 409 Conflict si el correo ya existe")
  void registerCorreoDuplicadoLanza409() {
    UsuarioRequestDTO request = new UsuarioRequestDTO(
        "Ana", "Lopez", "ana@apexiron.com", "ApexIron2026!", "5512345678", "Av. Sur 10");
    when(usuarioRepository.existsByCorreoIgnoreCase("ana@apexiron.com")).thenReturn(true);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> authService.register(request));
    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
  }

  @Test
  @DisplayName("login devuelve JWT cuando las credenciales son validas y 401 cuando fallan")
  void loginCasos() {
    Usuario usuario = crearUsuario(3, "carlos@apexiron.com", "$2a$10$hashCarlos", false);
    when(usuarioRepository.findByCorreoIgnoreCase("carlos@apexiron.com")).thenReturn(Optional.of(usuario));
    when(passwordEncoder.matches("ApexIron2026!", "$2a$10$hashCarlos")).thenReturn(true);
    when(jwtService.generateToken(usuario)).thenReturn("jwt-carlos");
    when(jwtService.getExpirationMs()).thenReturn(3600000L);

    AuthResponseDTO ok = authService.login(new LoginRequestDTO("  CARLOS@apexiron.com ", "ApexIron2026!"));
    assertEquals("jwt-carlos", ok.token());
    assertEquals(3, ok.usuario().id());

    when(passwordEncoder.matches("Incorrecta1!", "$2a$10$hashCarlos")).thenReturn(false);
    ResponseStatusException exClaveMala = assertThrows(
        ResponseStatusException.class,
        () -> authService.login(new LoginRequestDTO("carlos@apexiron.com", "Incorrecta1!")));
    assertEquals(HttpStatus.UNAUTHORIZED, exClaveMala.getStatusCode());

    when(usuarioRepository.findByCorreoIgnoreCase("nadie@apexiron.com")).thenReturn(Optional.empty());
    ResponseStatusException exNoExiste = assertThrows(
        ResponseStatusException.class,
        () -> authService.login(new LoginRequestDTO("nadie@apexiron.com", "ApexIron2026!")));
    assertEquals(HttpStatus.UNAUTHORIZED, exNoExiste.getStatusCode());
  }

  @Test
  @DisplayName("me devuelve datos del usuario autenticado y 401 sin sesion")
  void meCasos() {
    ResponseStatusException exSinSesion = assertThrows(
        ResponseStatusException.class, () -> authService.me());
    assertEquals(HttpStatus.UNAUTHORIZED, exSinSesion.getStatusCode());

    AuthenticatedUser principal = new AuthenticatedUser(8, "me@apexiron.com", false);
    SecurityContextHolder.getContext().setAuthentication(
        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

    Usuario usuario = crearUsuario(8, "me@apexiron.com", "$2a$10$hashMe", false);
    when(usuarioRepository.findById(8)).thenReturn(Optional.of(usuario));

    UsuarioResponseDTO me = authService.me();
    assertEquals(8, me.id());
    assertEquals("me@apexiron.com", me.correo());
  }

  private Usuario crearUsuario(Integer id, String correo, String hash, boolean admin) {
    Usuario u = new Usuario("Nombre", "Apellido", correo, hash, "5512345678", "Dir 1");
    u.setIsAdmin(admin);
    asignarId(u, id);
    return u;
  }

  private void asignarId(Usuario usuario, Integer id) {
    try {
      Field field = Usuario.class.getDeclaredField("id");
      field.setAccessible(true);
      field.set(usuario, id);
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException(e);
    }
  }
}
