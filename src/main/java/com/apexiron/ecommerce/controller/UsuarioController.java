package com.apexiron.ecommerce.controller;

import java.util.List;

// se eliminaron importaciones duplicadas y sin uso para mantener el controlador limpio y evitar advertencias al compilar
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.apexiron.ecommerce.dto.UsuarioRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.dto.UsuarioUpdateRequestDTO;
import com.apexiron.ecommerce.service.UsuarioService;

import jakarta.validation.Valid;

/**
 * Controlador REST encargado de gestionar las operaciones
 * relacionadas con los usuarios del sistema.
 *
 * Expone los endpoints necesarios para consultar, registrar,
 * actualizar y eliminar usuarios a través de la API.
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
  // se agrego la diagonal inicial en la ruta y el nombre explicito en la variable de ruta porque sin ellos puede fallar la resolucion del parametro segun la compilacion
  @GetMapping("/{id}")
  public ResponseEntity<UsuarioResponseDTO> getUsuarioById(@PathVariable("id") Integer id) {
    UsuarioResponseDTO usuario = service.getUsuarioById(id);

    return ResponseEntity.ok(usuario);
  }

  // se agrego la diagonal inicial en la ruta y el nombre explicito en la variable de ruta porque sin ellos puede fallar la resolucion del parametro segun la compilacion
  // se cambio el dto de entrada en la actualizacion para que la contrasena sea opcional al editar otros datos del usuario
  @PutMapping("/{id}")
  public ResponseEntity<UsuarioResponseDTO> updateUsuario(
          @PathVariable("id") Integer id,
          @Valid @RequestBody UsuarioUpdateRequestDTO usuario) {

    UsuarioResponseDTO updated = service.updateUsuario(id, usuario);
    return ResponseEntity.ok(updated);
  }

  // se agrego la diagonal inicial en la ruta y el nombre explicito en la variable de ruta porque sin ellos puede fallar la resolucion del parametro segun la compilacion
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteUsuario(@PathVariable("id") Integer id) {
    service.deleteUsuario(id);
    return ResponseEntity.noContent().build();
  }

  /**
   * Registra un nuevo usuario en el sistema.
   *
   * @param input datos del usuario a registrar
   * @return respuesta HTTP con el usuario creado y el código de
   *         estado {@code 201 CREATED}
   */
  // se retiro el bloque de captura en el registro porque el servicio ya convierte los errores de integridad y validacion en respuestas de estado apropiadas
  @PostMapping
  public ResponseEntity<UsuarioResponseDTO> addUsuario(
      @Valid @RequestBody UsuarioRequestDTO input) {
    UsuarioResponseDTO created = service.addUsuario(input);
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }
}
