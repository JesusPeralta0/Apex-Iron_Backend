package com.apexiron.ecommerce.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.UsuarioRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.service.UsuarioService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PutMapping;
import com.apexiron.ecommerce.dto.UsuarioRequestDTO;
import org.springframework.web.bind.annotation.DeleteMapping;
/**
 * Controlador REST encargado de gestionar las operaciones
 * relacionadas con los usuarios del sistema.
 *
 * Expone los endpoints necesarios para consultar y registrar
 * usuarios a través de la API.
 *
 * Todas las rutas de este controlador se encuentran bajo
 * {@code /api/usuarios}.
 */
@RestController
@RequestMapping(path = "/api/usuarios")
public class UsuarioController {

  private final UsuarioService service;

  /**
   * Construye una nueva instancia del controlador de usuarios.
   *
   * @param service servicio encargado de la lógica de negocio
   *                relacionada con los usuarios
   */
  @Autowired
  public UsuarioController(UsuarioService service) {
    this.service = service;
  }

  /**
   * Obtiene la lista completa de usuarios registrados
   * en el sistema.
   *
   * @return respuesta HTTP con la colección de usuarios
   *         y código de estado {@code 200 OK}
   */
  @GetMapping
  public ResponseEntity<List<UsuarioResponseDTO>> getUsuarios() {
    return ResponseEntity.ok(service.getUsuarios());
  }

  /**
   * Obtiene un usuario a partir de su id.
   *
   * @param id identificador único del usuario
   * @return respuesta HTTP con la información del usuario
   *         solicitado y código de estado {@code 200 OK}
   */
  @GetMapping("{id}")
  public ResponseEntity<UsuarioResponseDTO> getUsuarioById(@PathVariable Integer id) {
    UsuarioResponseDTO usuario = service.getUsuarioById(id);

    return ResponseEntity.ok(usuario);
  }

  @PutMapping("{id}")
  public ResponseEntity<UsuarioResponseDTO> updateUsuario(
          @PathVariable Integer id,
          @Valid @RequestBody UsuarioRequestDTO usuario) {

    UsuarioResponseDTO updated = service.updateUsuario(id, usuario);
    return ResponseEntity.ok(updated);
  }

  @DeleteMapping("{id}")
  public ResponseEntity<Void> deleteUsuario(@PathVariable Integer id) {
    service.deleteUsuario(id);
    return ResponseEntity.noContent().build();
  }

  /**
   * Registra un nuevo usuario en el sistema.
   *
   * @param user datos del usuario a registrar
   * @return respuesta HTTP con el usuario creado y el código de
   *         estado {@code 201 CREATED}
   * 
   * @throws ResponseStatusException {@code 400 BAD REQUEST}
   *         si los datos proporcionados son inválidos
   * @throws ResponseStatusException {@code 409 CONFLICT}
   *         si se produce una violación de las restricciones de
   *         integridad de la base de datos si el objeto recibido
   *         es null
   */
  @PostMapping
  public ResponseEntity<UsuarioResponseDTO> addUsuario(
      @Valid @RequestBody UsuarioRequestDTO input) {
    try {
      UsuarioResponseDTO created = service.addUsuario(input);
      return ResponseEntity.status(HttpStatus.CREATED).body(created);
    } catch (DataIntegrityViolationException exception) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Error de integridad en la base de datos.",
          exception);
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "El usuario a registrar está mal formado en alguno de sus parámetros",
          exception);
    }
  }
}
