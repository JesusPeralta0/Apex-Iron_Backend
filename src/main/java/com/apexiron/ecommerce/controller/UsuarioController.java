package com.apexiron.ecommerce.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.service.UsuarioService;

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
}
