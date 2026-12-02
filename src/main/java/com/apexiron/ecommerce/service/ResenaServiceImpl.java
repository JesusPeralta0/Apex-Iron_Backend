package com.apexiron.ecommerce.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.ResenaRequestDTO;
import com.apexiron.ecommerce.dto.ResenaResponseDTO;
import com.apexiron.ecommerce.model.Producto;
import com.apexiron.ecommerce.model.Resena;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.ProductoRepository;
import com.apexiron.ecommerce.repository.ResenaRepository;
import com.apexiron.ecommerce.repository.UsuarioRepository;
import com.apexiron.ecommerce.security.AuthenticatedUser;
import com.apexiron.ecommerce.security.SecurityUtils;

@Service
@Transactional
public class ResenaServiceImpl implements ResenaService {

  private final ResenaRepository resenaRepository;
  private final ProductoRepository productoRepository;
  private final UsuarioRepository usuarioRepository;

  public ResenaServiceImpl(
      ResenaRepository resenaRepository,
      ProductoRepository productoRepository,
      UsuarioRepository usuarioRepository) {
    this.resenaRepository = resenaRepository;
    this.productoRepository = productoRepository;
    this.usuarioRepository = usuarioRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public List<ResenaResponseDTO> listarPorProducto(Integer idProducto) {
    validarId(idProducto, "El ID del producto debe ser mayor a cero");
    if (!productoRepository.existsById(idProducto)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto);
    }
    return resenaRepository.findByProducto_IdOrderByFechaCreacionDescIdResenaDesc(idProducto)
        .stream()
        .map(this::mapearADto)
        .toList();
  }

  @Override
  public ResenaResponseDTO crearResena(Integer idProducto, ResenaRequestDTO request) {
    validarId(idProducto, "El ID del producto debe ser mayor a cero");
    if (request == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos de la reseña son obligatorios");
    }

    AuthenticatedUser autenticado = SecurityUtils.requireAuthenticatedUser();

    Producto producto = productoRepository.findById(idProducto)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto));
    Usuario usuario = usuarioRepository.findById(autenticado.id())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

    Resena nueva = new Resena(
        producto,
        usuario,
        request.calificacion(),
        request.comentario().trim(),
        LocalDateTime.now());
    Resena guardada = resenaRepository.saveAndFlush(nueva);

    actualizarCalificacionPromedio(producto);
    return mapearADto(guardada);
  }

  @Override
  public void eliminarResena(Integer idProducto, Integer idResena) {
    validarId(idProducto, "El ID del producto debe ser mayor a cero");
    validarId(idResena, "El ID de la reseña debe ser mayor a cero");

    Resena resena = resenaRepository.findByIdResenaAndProducto_Id(idResena, idProducto)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reseña no encontrada"));

    Integer propietarioId = resena.getUsuario() != null ? resena.getUsuario().getId() : null;
    SecurityUtils.requireAdminOrOwner(propietarioId);

    Producto producto = resena.getProducto();
    resenaRepository.delete(resena);
    resenaRepository.flush();

    if (producto != null) {
      actualizarCalificacionPromedio(producto);
    }
  }

  private void actualizarCalificacionPromedio(Producto producto) {
    Double promedio = resenaRepository.calcularPromedioPorProducto(producto.getIdProducto());
    if (promedio == null) {
      producto.setCalificacion(null);
    } else {
      producto.setCalificacion(BigDecimal.valueOf(promedio).setScale(1, RoundingMode.HALF_UP));
    }
    productoRepository.save(producto);
  }

  private void validarId(Integer id, String mensaje) {
    if (id == null || id <= 0) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
  }

  private ResenaResponseDTO mapearADto(Resena r) {
    Integer productoId = r.getProducto() != null ? r.getProducto().getIdProducto() : null;
    Integer usuarioId = r.getUsuario() != null ? r.getUsuario().getId() : null;
    String nombreUsuario = "Cliente";
    if (r.getUsuario() != null) {
      String nombre = r.getUsuario().getNombre() != null ? r.getUsuario().getNombre().trim() : "";
      String apellido = r.getUsuario().getApellido() != null ? r.getUsuario().getApellido().trim() : "";
      String completo = (nombre + " " + apellido).trim();
      if (!completo.isEmpty()) {
        nombreUsuario = completo;
      }
    }
    return new ResenaResponseDTO(
        r.getIdResena(),
        productoId,
        usuarioId,
        nombreUsuario,
        r.getCalificacion(),
        r.getComentario(),
        r.getFechaCreacion());
  }
}
