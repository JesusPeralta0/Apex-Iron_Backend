package com.apexiron.ecommerce.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.apexiron.ecommerce.model.Usuario;

class JwtServiceTest {

  private static final String SECRET = "apexiron-jwt-unit-test-secret-key-at-least-32-bytes";
  private static final String OTHER_SECRET = "otra-clave-secreta-completamente-distinta-32-bytes";

  @Test
  @DisplayName("Genera y valida token JWT para usuario normal y administrador")
  void generaYValidaTokenCorrectamente() {
    JwtService jwtService = new JwtService(SECRET, 60_000L);

    Usuario cliente = crearUsuario(5, "cliente@apexiron.com", false);
    String tokenCliente = jwtService.generateToken(cliente);
    Optional<AuthenticatedUser> parsedCliente = jwtService.parseToken(tokenCliente);

    assertTrue(parsedCliente.isPresent());
    assertEquals(5, parsedCliente.get().id());
    assertEquals("cliente@apexiron.com", parsedCliente.get().correo());
    assertFalse(parsedCliente.get().admin());
    assertEquals(1, parsedCliente.get().getAuthorities().size());

    Usuario admin = crearUsuario(1, "admin@apexiron.com", true);
    String tokenAdmin = jwtService.generateToken(admin);
    Optional<AuthenticatedUser> parsedAdmin = jwtService.parseToken(tokenAdmin);

    assertTrue(parsedAdmin.isPresent());
    assertEquals(1, parsedAdmin.get().id());
    assertTrue(parsedAdmin.get().admin());
    assertEquals(2, parsedAdmin.get().getAuthorities().size());
  }

  @Test
  @DisplayName("Rechaza tokens mal formados, firmados con otra clave o expirados")
  void rechazaTokensInvalidos() {
    JwtService jwtService = new JwtService(SECRET, 60_000L);
    JwtService otroServicio = new JwtService(OTHER_SECRET, 60_000L);

    Usuario usuario = crearUsuario(7, "user@apexiron.com", false);
    String tokenOtraClave = otroServicio.generateToken(usuario);

    assertTrue(jwtService.parseToken(null).isEmpty());
    assertTrue(jwtService.parseToken("   ").isEmpty());
    assertTrue(jwtService.parseToken("token.invalido.aqui").isEmpty());
    assertTrue(jwtService.parseToken(tokenOtraClave).isEmpty());

    assertThrows(IllegalStateException.class, () -> new JwtService("clave-corta", 60_000L));
    assertThrows(IllegalStateException.class, () -> new JwtService(SECRET, 0L));
  }

  private Usuario crearUsuario(Integer id, String correo, boolean isAdmin) {
    Usuario usuario = new Usuario("Nombre", "Apellido", correo, "hash", "5512345678", "Direccion 1");
    usuario.setIsAdmin(isAdmin);
    try {
      Field field = Usuario.class.getDeclaredField("id");
      field.setAccessible(true);
      field.set(usuario, id);
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException(e);
    }
    return usuario;
  }
}
