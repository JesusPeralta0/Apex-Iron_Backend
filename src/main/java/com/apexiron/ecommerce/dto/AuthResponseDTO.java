package com.apexiron.ecommerce.dto;

// se creo este dto para devolver el token firmado junto con los datos publicos del usuario autenticado
public record AuthResponseDTO(
    String token,
    String tokenType,
    long expiresInMs,
    UsuarioResponseDTO usuario
) {

  public static AuthResponseDTO bearer(String token, long expiresInMs, UsuarioResponseDTO usuario) {
    return new AuthResponseDTO(token, "Bearer", expiresInMs, usuario);
  }
}
