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

import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.service.UsuarioService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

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
@RequestMapping(path = "/api/usuarios/")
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
   * 
   * Cambiar firma con UsuarioResponseDTO
   */
  @GetMapping
  public ResponseEntity<List<Usuario>> getUsuarios() {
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

  /**
   * Registra un nuevo usuario en el sistema.
   *
   * En caso de éxito devuelve el usuario creado junto
   * con el código de estado {@code 201 CREATED}.
   *
   * Si se produce una violación de las restricciones
   * de integridad de la base de datos, se devolverá un
   * {@code 409 CONFLICT}.
   *
   * Si los datos proporcionados son inválidos, se
   * devolverá un {@code 400 BAD REQUEST}.
   *
   * @param user datos del usuario a registrar
   * @return respuesta HTTP con el usuario creado
   * 
   * Cambiar firma con UsuarioResponseDTO
   */
  @PostMapping
  public ResponseEntity<Usuario> addUsuario(@RequestBody Usuario user) {
    try {
      Usuario created = service.addUsuario(user);
      return ResponseEntity.status(HttpStatus.CREATED).body(created);
    } catch (DataIntegrityViolationException exception) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Error de integridad en la base de datos.",
          exception
      );
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "El usuario a registrar está mal formado en alguno de sus parámetros",
        exception
      );
    }
  }
}
