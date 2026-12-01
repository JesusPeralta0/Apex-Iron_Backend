package com.apexiron.ecommerce.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class UsuarioRequestDTOTest {

  private static Validator validator;

  @BeforeAll
  static void setUpValidator() {
    ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
    validator = factory.getValidator();
  }

  @Test
  @DisplayName("UsuarioRequestDTO valido con simbolos especiales en contrasena pasa validacion")
  void requestValidoConSimbolosEnContrasena() {
    UsuarioRequestDTO dto = new UsuarioRequestDTO(
        "Carlos",
        "Estrada",
        "carlos@apexiron.com",
        "ApexIron2026!",
        "5512345678",
        "Av. Reforma 100");

    Set<ConstraintViolation<UsuarioRequestDTO>> violations = validator.validate(dto);

    assertTrue(violations.isEmpty());
  }

  @Test
  @DisplayName("UsuarioRequestDTO rechaza contrasena sin numeros o con espacios con mensaje en espanol")
  void requestRechazaContrasenaInvalida() {
    UsuarioRequestDTO sinNumeros = new UsuarioRequestDTO(
        "Carlos",
        "Estrada",
        "carlos@apexiron.com",
        "SoloLetras!",
        "5512345678",
        "Av. Reforma 100");

    Set<ConstraintViolation<UsuarioRequestDTO>> violations = validator.validate(sinNumeros);

    assertFalse(violations.isEmpty());
    assertTrue(violations.stream()
        .anyMatch(v -> v.getMessage().contains("La contraseña debe tener al menos 8 caracteres")));

    UsuarioRequestDTO conEspacios = new UsuarioRequestDTO(
        "Carlos",
        "Estrada",
        "carlos@apexiron.com",
        "Clave 1234",
        "5512345678",
        "Av. Reforma 100");

    assertFalse(validator.validate(conEspacios).isEmpty());
  }

  @Test
  @DisplayName("UsuarioRequestDTO rechaza correo invalido, telefono distinto a 10 digitos y campos vacios")
  void requestRechazaCamposInvalidos() {
    UsuarioRequestDTO invalido = new UsuarioRequestDTO(
        " ",
        "",
        "correo-invalido",
        "abc1",
        "55123",
        "");

    Set<ConstraintViolation<UsuarioRequestDTO>> violations = validator.validate(invalido);

    assertTrue(violations.size() >= 6);
  }

  @Test
  @DisplayName("UsuarioUpdateRequestDTO permite omitir contrasena o enviarla vacia, y valida si se envia una nueva")
  void updateRequestPermiteContrasenaOpcional() {
    UsuarioUpdateRequestDTO sinContrasena = new UsuarioUpdateRequestDTO(
        "Carlos",
        "Estrada",
        "carlos@apexiron.com",
        null,
        "5512345678",
        "Av. Reforma 100");
    assertTrue(validator.validate(sinContrasena).isEmpty());

    UsuarioUpdateRequestDTO contrasenaVacia = new UsuarioUpdateRequestDTO(
        "Carlos",
        "Estrada",
        "carlos@apexiron.com",
        "",
        "5512345678",
        "Av. Reforma 100");
    assertTrue(validator.validate(contrasenaVacia).isEmpty());

    UsuarioUpdateRequestDTO contrasenaNuevaValida = new UsuarioUpdateRequestDTO(
        "Carlos",
        "Estrada",
        "carlos@apexiron.com",
        "NuevaClave9$",
        "5512345678",
        "Av. Reforma 100");
    assertTrue(validator.validate(contrasenaNuevaValida).isEmpty());

    UsuarioUpdateRequestDTO contrasenaNuevaInvalida = new UsuarioUpdateRequestDTO(
        "Carlos",
        "Estrada",
        "carlos@apexiron.com",
        "corta1",
        "5512345678",
        "Av. Reforma 100");
    assertFalse(validator.validate(contrasenaNuevaInvalida).isEmpty());
  }
}
