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

import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.service.UsuarioService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping(path = "/ecommerce/usuarios")
public class UsuarioController {

  private final UsuarioService service;

  @Autowired
  public UsuarioController(UsuarioService service) {
    this.service = service;
  }// constructor

  @GetMapping("/")
  public List<Usuario> getUsuarios() {
    return service.getUsuarios();
  }// getUsuarios

  @GetMapping("/{id}")
  public Usuario obtener(@PathVariable Integer id) {
    return service.obtenerUsuario(id);
  }

  @PostMapping("/")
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
