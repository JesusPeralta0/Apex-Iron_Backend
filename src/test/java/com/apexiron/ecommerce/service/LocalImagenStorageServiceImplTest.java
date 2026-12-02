package com.apexiron.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class LocalImagenStorageServiceImplTest {

  private static final byte[] PNG_HEADER = new byte[] {
      (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02
  };

  private static final byte[] JPG_HEADER = new byte[] {
      (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10
  };

  @TempDir
  Path tempDir;

  @Test
  @DisplayName("Guarda imagenes PNG y JPG validas en el directorio configurado y permite eliminarlas")
  void guardaYEliminaImagenesValidas() {
    LocalImagenStorageServiceImpl storage = new LocalImagenStorageServiceImpl(tempDir.toString());

    MockMultipartFile png = new MockMultipartFile("files", "frontal.png", "image/png", PNG_HEADER);
    MockMultipartFile jpg = new MockMultipartFile("files", "lateral.jpg", "image/jpeg", JPG_HEADER);

    List<String> urls = storage.guardarImagenesProducto(List.of(png, jpg));

    assertEquals(2, urls.size());
    assertTrue(urls.get(0).startsWith("/uploads/productos/"));
    assertTrue(urls.get(0).endsWith(".png"));
    assertTrue(urls.get(1).endsWith(".jpg"));

    Path archivo0 = tempDir.resolve("productos").resolve(urls.get(0).substring("/uploads/productos/".length()));
    Path archivo1 = tempDir.resolve("productos").resolve(urls.get(1).substring("/uploads/productos/".length()));
    assertTrue(Files.exists(archivo0));
    assertTrue(Files.exists(archivo1));

    storage.eliminarSiEsLocal(urls.get(0));
    assertFalse(Files.exists(archivo0));
    assertTrue(Files.exists(archivo1));

    // ignora rutas externas o estaticas sin lanzar error
    storage.eliminarSiEsLocal("/res/productos/estatica.png");
    storage.eliminarSiEsLocal("/uploads/productos/../escape.png");
  }

  @Test
  @DisplayName("Rechaza archivos vacios, MIME no permitido y archivos falsos sin firma de imagen")
  void rechazaArchivosInvalidos() {
    LocalImagenStorageServiceImpl storage = new LocalImagenStorageServiceImpl(tempDir.toString());

    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ResponseStatusException.class, () -> storage.guardarImagenesProducto(List.of())).getStatusCode());

    MockMultipartFile vacio = new MockMultipartFile("files", "vacio.png", "image/png", new byte[0]);
    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ResponseStatusException.class, () -> storage.guardarImagenesProducto(List.of(vacio))).getStatusCode());

    MockMultipartFile script = new MockMultipartFile("files", "hack.js", "application/javascript", "alert(1)".getBytes());
    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ResponseStatusException.class, () -> storage.guardarImagenesProducto(List.of(script))).getStatusCode());

    MockMultipartFile falsoPng = new MockMultipartFile("files", "falso.png", "image/png", "no-es-png-real".getBytes());
    assertEquals(HttpStatus.BAD_REQUEST,
        assertThrows(ResponseStatusException.class, () -> storage.guardarImagenesProducto(List.of(falsoPng))).getStatusCode());
  }
}
