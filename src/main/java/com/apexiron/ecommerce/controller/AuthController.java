package com.apexiron.ecommerce.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.apexiron.ecommerce.dto.AuthResponseDTO;
import com.apexiron.ecommerce.dto.ForgotPasswordRequestDTO;
import com.apexiron.ecommerce.dto.LoginRequestDTO;
import com.apexiron.ecommerce.dto.MessageResponseDTO;
import com.apexiron.ecommerce.dto.ResetPasswordRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.service.AuthService;
import com.apexiron.ecommerce.service.PasswordResetService;

import jakarta.validation.Valid;

// se creo este controlador para exponer registro, inicio de sesion, restauracion de sesion y recuperacion de contrasena
@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final AuthService authService;
  private final PasswordResetService passwordResetService;

  public AuthController(
      AuthService authService,
      PasswordResetService passwordResetService) {
    this.authService = authService;
    this.passwordResetService = passwordResetService;
  }

  @PostMapping("/register")
  public ResponseEntity<AuthResponseDTO> register(@Valid @RequestBody UsuarioRequestDTO request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
  }

  @PostMapping("/login")
  public ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
    return ResponseEntity.ok(authService.login(request));
  }

  @PostMapping("/forgot-password")
  public ResponseEntity<MessageResponseDTO> forgotPassword(
      @Valid @RequestBody ForgotPasswordRequestDTO request) {
    return ResponseEntity.ok(passwordResetService.solicitarRecuperacion(request));
  }

  @PostMapping("/reset-password")
  public ResponseEntity<MessageResponseDTO> resetPassword(
      @Valid @RequestBody ResetPasswordRequestDTO request) {
    return ResponseEntity.ok(passwordResetService.restablecerContrasena(request));
  }

  @GetMapping("/me")
  public ResponseEntity<UsuarioResponseDTO> me() {
    return ResponseEntity.ok(authService.me());
  }
}
