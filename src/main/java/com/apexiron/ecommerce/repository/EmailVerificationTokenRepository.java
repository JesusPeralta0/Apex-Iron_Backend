package com.apexiron.ecommerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.apexiron.ecommerce.model.EmailVerificationToken;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Integer> {

  Optional<EmailVerificationToken> findTopByUsuario_IdAndUsadoFalseOrderByFechaCreacionDesc(Integer usuarioId);

  List<EmailVerificationToken> findByUsuario_IdAndUsadoFalse(Integer usuarioId);
}
