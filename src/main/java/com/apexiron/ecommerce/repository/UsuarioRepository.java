package com.apexiron.ecommerce.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.apexiron.ecommerce.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

  boolean existsByCorreo(String correo);

}
