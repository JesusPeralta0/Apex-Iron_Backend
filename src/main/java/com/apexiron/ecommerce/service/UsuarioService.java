package com.apexiron.ecommerce.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.UsuarioRepository;

@Service
public class UsuarioService {
  private final UsuarioRepository repository;

  @Autowired
  // PasswordEncoder encoder;
  public UsuarioService(UsuarioRepository repository) {
    this.repository = repository;
  }// constructor

  public List<Usuario> getUsuarios() {
    return repository.findAll();
  }// getUsuarios
}
