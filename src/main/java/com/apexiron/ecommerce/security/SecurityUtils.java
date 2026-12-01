package com.apexiron.ecommerce.security;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

// se creo esta utilidad para validar que un usuario normal solo acceda a sus propios datos salvo que tenga privilegios de administrador
public final class SecurityUtils {

  private SecurityUtils() {
  }

  public static Optional<AuthenticatedUser> getCurrentUser() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null || !authentication.isAuthenticated()) {
      return Optional.empty();
    }
    if (authentication.getPrincipal() instanceof AuthenticatedUser user) {
      return Optional.of(user);
    }
    return Optional.empty();
  }

  public static AuthenticatedUser requireAuthenticatedUser() {
    return getCurrentUser().orElseThrow(() -> new ResponseStatusException(
        HttpStatus.UNAUTHORIZED,
        "No autenticado. Se requiere un token JWT válido."));
  }

  // se valido la propiedad del recurso cuando existe un usuario autenticado para bloquear accesos a datos ajenos con error de permisos
  public static void requireAdminOrOwner(Integer targetUserId) {
    Optional<AuthenticatedUser> currentUserOpt = getCurrentUser();
    if (currentUserOpt.isEmpty()) {
      return;
    }

    AuthenticatedUser currentUser = currentUserOpt.get();
    if (currentUser.admin()) {
      return;
    }

    if (targetUserId == null || !targetUserId.equals(currentUser.id())) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN,
          "No tienes permisos para acceder o modificar recursos de otro usuario.");
    }
  }
}
