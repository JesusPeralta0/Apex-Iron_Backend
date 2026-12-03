package com.apexiron.ecommerce.repository;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import com.apexiron.ecommerce.model.Usuario;

@DataJpaTest
class UsuarioRepositoryTest {

  @Autowired
  private UsuarioRepository usuarioRepository;

  @Test
  @DisplayName("Guarda usuario y verifica existencia de correo ignorando mayusculas y minusculas")
  void guardaYBuscaCorreoSinDistinguirMayusculas() {
    Usuario guardado = usuarioRepository.saveAndFlush(new Usuario(
        "Raul",
        "Nuno",
        "raul@apexiron.com",
        "ApexIron2026!",
        "5511223344",
        "Av. Insurgentes 200"));

    assertNotNull(guardado.getId());
    assertFalse(guardado.getIsAdmin());
    assertTrue(usuarioRepository.existsByCorreo("raul@apexiron.com"));
    assertTrue(usuarioRepository.existsByCorreoIgnoreCase("RAUL@APEXIRON.COM"));
    assertFalse(usuarioRepository.existsByCorreoIgnoreCase("otro@apexiron.com"));
  }

  @Test
  @DisplayName("Rechaza guardar dos usuarios con el mismo correo")
  void rechazaCorreoDuplicado() {
    usuarioRepository.saveAndFlush(new Usuario(
        "Yessi",
        "Chaparro",
        "yessi@apexiron.com",
        "ApexIron2026!",
        "5511223355",
        "Calle Sur 12"));

    Usuario duplicado = new Usuario(
        "Otra",
        "Persona",
        "yessi@apexiron.com",
        "OtraClave2026!",
        "5511223366",
        "Calle Sur 14");

    assertThrows(DataIntegrityViolationException.class,
        () -> usuarioRepository.saveAndFlush(duplicado));
  }
}
