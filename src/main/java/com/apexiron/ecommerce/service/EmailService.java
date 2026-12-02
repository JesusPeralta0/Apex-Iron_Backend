package com.apexiron.ecommerce.service;

public interface EmailService {

  void enviarCodigoRecuperacion(
      String correoDestino,
      String nombreUsuario,
      String codigo,
      int minutosExpiracion);
}
