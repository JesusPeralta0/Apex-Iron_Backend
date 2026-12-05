package com.apexiron.ecommerce.service;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

// envia correos transaccionales via api https de resend; en local sin api key registra el codigo en consola
@Service
public class ResendEmailServiceImpl implements EmailService {

  private static final Logger log = LoggerFactory.getLogger(ResendEmailServiceImpl.class);

  private final RestClient restClient;
  private final String apiKey;
  private final String remitente;

  public ResendEmailServiceImpl(
      @Value("${app.mail.resend.api-key:}") String apiKey,
      @Value("${app.mail.from:Apex-Iron <no-reply@carlosestrchz.me>}") String remitente,
      @Value("${app.mail.resend.base-url:https://api.resend.com}") String baseUrl) {
    this.apiKey = apiKey != null ? apiKey.trim() : "";
    this.remitente = remitente;
    this.restClient = RestClient.builder()
        .baseUrl(baseUrl)
        .build();
  }

  @Override
  public void enviarCodigoRecuperacion(
      String correoDestino,
      String nombreUsuario,
      String codigo,
      int minutosExpiracion) {
    if (apiKey.isEmpty()) {
      log.info(
          "[MODO LOCAL - SIN RESEND_API_KEY] Código de recuperación para {}: {} (expira en {} min)",
          correoDestino,
          codigo,
          minutosExpiracion);
      return;
    }

    String nombreSeguro = escaparHtml(nombreUsuario != null && !nombreUsuario.isBlank()
        ? nombreUsuario.trim()
        : "cliente");

    String html = """
        <div style="font-family: Arial, sans-serif; max-width: 520px; margin: 0 auto; padding: 24px; color: #1f2937;">
          <h2 style="margin-top: 0; color: #111827;">Apex-Iron — Recuperación de contraseña</h2>
          <p>Hola %s,</p>
          <p>Recibimos una solicitud para restablecer tu contraseña. Usa el siguiente código de verificación:</p>
          <div style="margin: 24px 0; padding: 16px; background-color: #f3f4f6; border-radius: 8px; text-align: center;">
            <span style="font-size: 32px; font-weight: bold; letter-spacing: 6px; color: #111827;">%s</span>
          </div>
          <p>Este código es válido durante <strong>%d minutos</strong> y solo puede utilizarse una vez.</p>
          <p style="font-size: 13px; color: #6b7280;">Si no solicitaste este cambio, puedes ignorar este correo de forma segura.</p>
        </div>
        """.formatted(nombreSeguro, codigo, minutosExpiracion);

    String textoPlano = String.format(
        "Hola %s,%n%nTu código de recuperación de contraseña de Apex-Iron es: %s%n"
            + "Este código expira en %d minutos.%n%n"
            + "Si no solicitaste este cambio, ignora este correo.",
        nombreUsuario != null && !nombreUsuario.isBlank() ? nombreUsuario.trim() : "cliente",
        codigo,
        minutosExpiracion);

    enviarViaResend(
        correoDestino,
        "Código de recuperación de contraseña — Apex-Iron",
        html,
        textoPlano,
        "No se pudo enviar el correo de recuperación en este momento. Intenta más tarde.");
  }

  @Override
  public void enviarCodigoVerificacion(
      String correoDestino,
      String nombreUsuario,
      String codigo,
      int minutosExpiracion) {
    if (apiKey.isEmpty()) {
      log.info(
          "[MODO LOCAL - SIN RESEND_API_KEY] Código de verificación de correo para {}: {} (expira en {} min)",
          correoDestino,
          codigo,
          minutosExpiracion);
      return;
    }

    String nombreSeguro = escaparHtml(nombreUsuario != null && !nombreUsuario.isBlank()
        ? nombreUsuario.trim()
        : "cliente");

    String html = """
        <div style="font-family: Arial, sans-serif; max-width: 520px; margin: 0 auto; padding: 24px; color: #1f2937;">
          <h2 style="margin-top: 0; color: #111827;">Apex-Iron — Verifica tu correo electrónico</h2>
          <p>¡Hola %s! Gracias por registrarte en Apex-Iron.</p>
          <p>Ingresa el siguiente código de 6 dígitos para confirmar tu correo y activar tu cuenta:</p>
          <div style="margin: 24px 0; padding: 16px; background-color: #f3f4f6; border-radius: 8px; text-align: center;">
            <span style="font-size: 32px; font-weight: bold; letter-spacing: 6px; color: #111827;">%s</span>
          </div>
          <p>Este código es válido durante <strong>%d minutos</strong> y solo puede utilizarse una vez.</p>
          <p style="font-size: 13px; color: #6b7280;">Si no creaste una cuenta en Apex-Iron, puedes ignorar este correo.</p>
        </div>
        """.formatted(nombreSeguro, codigo, minutosExpiracion);

    String textoPlano = String.format(
        "¡Hola %s!%n%nGracias por registrarte en Apex-Iron.%n"
            + "Tu código de verificación de correo es: %s%n"
            + "Este código expira en %d minutos.%n%n"
            + "Si no creaste una cuenta, ignora este correo.",
        nombreUsuario != null && !nombreUsuario.isBlank() ? nombreUsuario.trim() : "cliente",
        codigo,
        minutosExpiracion);

    enviarViaResend(
        correoDestino,
        "Verifica tu correo — Apex-Iron",
        html,
        textoPlano,
        "No se pudo enviar el correo de verificación en este momento. Intenta más tarde.");
  }

  private void enviarViaResend(
      String correoDestino,
      String asunto,
      String html,
      String textoPlano,
      String mensajeError) {
    Map<String, Object> payload = Map.of(
        "from", remitente,
        "to", List.of(correoDestino),
        "subject", asunto,
        "html", html,
        "text", textoPlano);

    try {
      restClient.post()
          .uri("/emails")
          .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
          .contentType(MediaType.APPLICATION_JSON)
          .body(payload)
          .retrieve()
          .toBodilessEntity();
    } catch (RestClientException ex) {
      log.error("Error enviando correo via Resend a {} ({})", correoDestino, asunto, ex);
      throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, mensajeError);
    }
  }

  private String escaparHtml(String texto) {
    return texto
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;");
  }
}
