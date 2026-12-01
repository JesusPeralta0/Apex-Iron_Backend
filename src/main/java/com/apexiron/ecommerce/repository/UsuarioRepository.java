package com.apexiron.ecommerce.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.apexiron.ecommerce.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

  boolean existsByCorreo(String correo);

  // se agrego esta consulta sin distinguir mayusculas porque si ya existe un correo guardado con formato distinto podria permitirse un registro duplicado
  boolean existsByCorreoIgnoreCase(String correo);

}
