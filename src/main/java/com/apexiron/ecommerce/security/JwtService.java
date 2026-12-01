package com.apexiron.ecommerce.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.apexiron.ecommerce.model.Usuario;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

// se creo este servicio para generar y validar tokens firmados que permitan mantener sesiones sin estado en el backend
@Service
public class JwtService {

  private static final int MIN_SECRET_BYTES = 32;

  private final SecretKey secretKey;
  private final long expirationMs;

  public JwtService(
      @Value("${app.jwt.secret}") String secret,
      @Value("${app.jwt.expiration-ms:86400000}") long expirationMs) {
    if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
      throw new IllegalStateException("La clave JWT debe tener al menos 32 bytes.");
    }
    if (expirationMs <= 0) {
      throw new IllegalStateException("El tiempo de expiración JWT debe ser mayor a cero.");
    }
    this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.expirationMs = expirationMs;
  }

  public String generateToken(Usuario usuario) {
    Date now = new Date();
    Date expiration = new Date(now.getTime() + expirationMs);
    boolean isAdmin = Boolean.TRUE.equals(usuario.getIsAdmin());

    return Jwts.builder()
        .subject(usuario.getCorreo())
        .claim("uid", usuario.getId())
        .claim("admin", isAdmin)
        .issuedAt(now)
        .expiration(expiration)
        .signWith(secretKey)
        .compact();
  }

  public Optional<AuthenticatedUser> parseToken(String token) {
    if (token == null || token.isBlank()) {
      return Optional.empty();
    }
    try {
      Claims claims = Jwts.parser()
          .verifyWith(secretKey)
          .build()
          .parseSignedClaims(token)
          .getPayload();

      Number uidNumber = claims.get("uid", Number.class);
      String correo = claims.getSubject();
      Boolean isAdmin = claims.get("admin", Boolean.class);

      if (uidNumber == null || correo == null || correo.isBlank()) {
        return Optional.empty();
      }
      return Optional.of(new AuthenticatedUser(
          uidNumber.intValue(),
          correo,
          Boolean.TRUE.equals(isAdmin)));
    } catch (JwtException | IllegalArgumentException ex) {
      return Optional.empty();
    }
  }

  public long getExpirationMs() {
    return expirationMs;
  }
}
