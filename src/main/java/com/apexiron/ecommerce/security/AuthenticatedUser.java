package com.apexiron.ecommerce.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

// se creo este objeto para representar al usuario autenticado dentro del contexto de seguridad sin exponer su contrasena
public record AuthenticatedUser(
    Integer id,
    String correo,
    boolean admin
) {

  public Collection<? extends GrantedAuthority> getAuthorities() {
    if (admin) {
      return List.of(
          new SimpleGrantedAuthority("ROLE_ADMIN"),
          new SimpleGrantedAuthority("ROLE_USER"));
    }
    return List.of(new SimpleGrantedAuthority("ROLE_USER"));
  }
}
