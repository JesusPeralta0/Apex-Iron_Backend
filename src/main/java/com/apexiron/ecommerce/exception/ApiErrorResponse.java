package com.apexiron.ecommerce.exception;

import java.time.Instant;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

// se creo este formato uniforme de respuesta para que el frontend reciba siempre la misma estructura ante cualquier error
public record ApiErrorResponse(
    Instant timestamp,
    int status,
    String error,
    String message,
    String path,
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    Map<String, String> errors
) {

  public static ApiErrorResponse of(int status, String error, String message, String path) {
    return new ApiErrorResponse(Instant.now(), status, error, message, path, Map.of());
  }

  public static ApiErrorResponse of(
      int status, String error, String message, String path, Map<String, String> errors) {
    return new ApiErrorResponse(Instant.now(), status, error, message, path, errors);
  }
}
