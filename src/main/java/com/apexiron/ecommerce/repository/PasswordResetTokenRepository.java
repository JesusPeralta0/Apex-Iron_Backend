package com.apexiron.ecommerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.apexiron.ecommerce.model.PasswordResetToken;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Integer> {

  Optional<PasswordResetToken> findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(Integer usuarioId);

  List<PasswordResetToken> findByUsuario_IdAndUsadoFalse(Integer usuarioId);
}
