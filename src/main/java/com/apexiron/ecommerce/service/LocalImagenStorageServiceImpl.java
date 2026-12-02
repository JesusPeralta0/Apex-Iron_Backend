package com.apexiron.ecommerce.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LocalImagenStorageServiceImpl implements ImagenStorageService {

  private static final Logger log = LoggerFactory.getLogger(LocalImagenStorageServiceImpl.class);

  private static final String SUBDIR_PRODUCTOS = "productos";
  private static final String URL_PREFIX = "/uploads/productos/";
  private static final int MAX_ARCHIVOS_POR_CARGA = 10;
  private static final long MAX_BYTES_POR_ARCHIVO = 5L * 1024L * 1024L;

  private static final Map<String, String> EXTENSION_POR_CONTENT_TYPE = Map.of(
      "image/jpeg", ".jpg",
      "image/jpg", ".jpg",
      "image/png", ".png",
      "image/webp", ".webp",
      "image/gif", ".gif"
  );

  private static final Set<String> EXTENSIONES_PERMITIDAS = Set.of(
      ".jpg", ".jpeg", ".png", ".webp", ".gif"
  );

  private final Path directorioProductos;

  public LocalImagenStorageServiceImpl(@Value("${app.uploads.dir:uploads}") String uploadsDir) {
    this.directorioProductos = Paths.get(uploadsDir)
        .toAbsolutePath()
        .normalize()
        .resolve(SUBDIR_PRODUCTOS)
        .normalize();
  }

  @Override
  public List<String> guardarImagenesProducto(List<MultipartFile> archivos) {
    if (archivos == null || archivos.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes enviar al menos una imagen");
    }
    if (archivos.size() > MAX_ARCHIVOS_POR_CARGA) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Solo se permiten hasta " + MAX_ARCHIVOS_POR_CARGA + " imágenes por carga");
    }

    try {
      Files.createDirectories(directorioProductos);
    } catch (IOException ex) {
      log.error("No se pudo preparar el directorio de imagenes {}", directorioProductos, ex);
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "No se pudo inicializar el almacenamiento de imágenes");
    }

    List<String> urls = new ArrayList<>();
    List<Path> archivosGuardados = new ArrayList<>();

    try {
      for (MultipartFile archivo : archivos) {
        if (archivo == null || archivo.isEmpty()) {
          throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se permiten archivos vacíos");
        }
        if (archivo.getSize() > MAX_BYTES_POR_ARCHIVO) {
          throw new ResponseStatusException(
              HttpStatus.valueOf(413),
              "Cada imagen debe pesar como máximo 5 MB");
        }

        String extension = resolverExtensionSegura(archivo);
        byte[] contenido = archivo.getBytes();
        if (!esCabeceraDeImagenValida(contenido, extension)) {
          throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
              "El archivo enviado no corresponde a una imagen válida (PNG, JPG, WEBP o GIF)");
        }

        String nombreArchivo = UUID.randomUUID() + extension;
        Path destino = directorioProductos.resolve(nombreArchivo).normalize();
        if (!destino.startsWith(directorioProductos)) {
          throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta de archivo inválida");
        }

        Files.write(destino, contenido);
        archivosGuardados.add(destino);
        urls.add(URL_PREFIX + nombreArchivo);
      }
      return urls;
    } catch (ResponseStatusException ex) {
      limpiarGuardadosParciales(archivosGuardados);
      throw ex;
    } catch (IOException ex) {
      limpiarGuardadosParciales(archivosGuardados);
      log.error("Error guardando imagenes de producto", ex);
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Error al almacenar las imágenes en el servidor");
    }
  }

  @Override
  public void eliminarSiEsLocal(String url) {
    if (url == null || !url.startsWith(URL_PREFIX)) {
      return;
    }
    String nombreArchivo = url.substring(URL_PREFIX.length());
    if (nombreArchivo.isBlank()
        || nombreArchivo.contains("/")
        || nombreArchivo.contains("\\")
        || nombreArchivo.contains("..")) {
      return;
    }

    Path archivo = directorioProductos.resolve(nombreArchivo).normalize();
    if (!archivo.startsWith(directorioProductos)) {
      return;
    }

    try {
      Files.deleteIfExists(archivo);
    } catch (IOException ex) {
      log.warn("No se pudo eliminar la imagen local {}", archivo, ex);
    }
  }

  private String resolverExtensionSegura(MultipartFile archivo) {
    String contentType = archivo.getContentType();
    String normalizado = contentType != null ? contentType.toLowerCase(Locale.ROOT).trim() : "";

    String extPorTipo = EXTENSION_POR_CONTENT_TYPE.get(normalizado);
    if (extPorTipo == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Formato de imagen no permitido. Usa PNG, JPG, WEBP o GIF");
    }

    String original = archivo.getOriginalFilename();
    if (original != null && original.contains(".")) {
      String extOriginal = original.substring(original.lastIndexOf('.')).toLowerCase(Locale.ROOT);
      if (!EXTENSIONES_PERMITIDAS.contains(extOriginal)) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Extensión de archivo no permitida. Usa PNG, JPG, WEBP o GIF");
      }
      return ".jpeg".equals(extOriginal) ? ".jpg" : extOriginal;
    }
    return extPorTipo;
  }

  private boolean esCabeceraDeImagenValida(byte[] bytes, String extension) {
    if (bytes == null || bytes.length < 4) {
      return false;
    }
    return switch (extension) {
      case ".png" -> bytes.length >= 8
          && (bytes[0] & 0xFF) == 0x89
          && bytes[1] == 0x50
          && bytes[2] == 0x4E
          && bytes[3] == 0x47;
      case ".jpg", ".jpeg" -> (bytes[0] & 0xFF) == 0xFF
          && (bytes[1] & 0xFF) == 0xD8
          && (bytes[2] & 0xFF) == 0xFF;
      case ".gif" -> bytes.length >= 6
          && bytes[0] == 'G'
          && bytes[1] == 'I'
          && bytes[2] == 'F'
          && bytes[3] == '8';
      case ".webp" -> bytes.length >= 12
          && bytes[0] == 'R'
          && bytes[1] == 'I'
          && bytes[2] == 'F'
          && bytes[3] == 'F'
          && bytes[8] == 'W'
          && bytes[9] == 'E'
          && bytes[10] == 'B'
          && bytes[11] == 'P';
      default -> false;
    };
  }

  private void limpiarGuardadosParciales(List<Path> archivos) {
    for (Path path : archivos) {
      try {
        Files.deleteIfExists(path);
      } catch (IOException ex) {
        log.warn("No se pudo limpiar archivo parcial {}", path, ex);
      }
    }
  }
}
