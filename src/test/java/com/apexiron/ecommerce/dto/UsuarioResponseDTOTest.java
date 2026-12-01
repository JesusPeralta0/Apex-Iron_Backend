package com.apexiron.ecommerce.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UsuarioResponseDTOTest {

  @Test
  @DisplayName("UsuarioResponseDTO almacena y expone correctamente los datos publicos del usuario")
  void exponeDatosPublicosSinContrasena() {
    UsuarioResponseDTO dto = new UsuarioResponseDTO(
        1,
        "Ana",
        "Lopez",
        "ana@apexiron.com",
        "5598765432",
        "Calle Norte 45",
        false);

    assertEquals(1, dto.id());
    assertEquals("Ana", dto.nombre());
    assertEquals("Lopez", dto.apellido());
    assertEquals("ana@apexiron.com", dto.correo());
    assertEquals("5598765432", dto.telefono());
    assertEquals("Calle Norte 45", dto.direccion());
    assertFalse(dto.isAdmin());
    assertTrue(dto.toString().contains("ana@apexiron.com"));
  }
}
