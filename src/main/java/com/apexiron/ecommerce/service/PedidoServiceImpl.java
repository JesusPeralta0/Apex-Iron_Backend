package com.apexiron.ecommerce.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.PedidoRequestDTO;
import com.apexiron.ecommerce.dto.PedidoResponseDTO;
import com.apexiron.ecommerce.model.Pedido;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.DetallePedidoRepository;
import com.apexiron.ecommerce.repository.PedidoRepository;
import com.apexiron.ecommerce.security.SecurityUtils;

import jakarta.persistence.EntityManager;

// implementacion del servicio de pedidos
@Service
@Transactional
public class PedidoServiceImpl implements PedidoService {

  private static final int MAX_ESTADO_LENGTH = 45;

  private final PedidoRepository pedidoRepository;
  private final DetallePedidoRepository detallePedidoRepository;
  private final EntityManager entityManager;

  public PedidoServiceImpl(
      PedidoRepository pedidoRepository,
      DetallePedidoRepository detallePedidoRepository,
      EntityManager entityManager) {
    this.pedidoRepository = pedidoRepository;
    this.detallePedidoRepository = detallePedidoRepository;
    this.entityManager = entityManager;
  }

  @Override
  @Transactional(readOnly = true)
  public List<PedidoResponseDTO> obtenerTodos() {
    return pedidoRepository.findAll()
        .stream()
        .map(this::convertirADto)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public PedidoResponseDTO obtenerPorId(Integer idPedido) {
    Pedido pedido = buscarPedidoExistente(idPedido);
    // se valido la propiedad del pedido para evitar que un cliente consulte pedidos de otro usuario
    Integer propietarioId = pedido.getUsuario() != null ? pedido.getUsuario().getId() : null;
    SecurityUtils.requireAdminOrOwner(propietarioId);
    return convertirADto(pedido);
  }

  @Override
  @Transactional(readOnly = true)
  public List<PedidoResponseDTO> obtenerPorUsuario(Integer usuarioId) {
    // se agrego la validacion de identificadores menores o iguales a cero para mantener consistencia con los demas servicios del proyecto
    if (usuarioId == null || usuarioId <= 0) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El id de usuario es obligatorio y debe ser mayor a cero");
    }
    // se valido la propiedad del listado para que un usuario normal solo consulte sus propios pedidos
    SecurityUtils.requireAdminOrOwner(usuarioId);
    return pedidoRepository.findByUsuario_Id(usuarioId)
        .stream()
        .map(this::convertirADto)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<PedidoResponseDTO> obtenerPorEstado(String estado) {
    String estadoValido = validarEstado(estado);
    return pedidoRepository.findByEstado(estadoValido)
        .stream()
        .map(this::convertirADto)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<PedidoResponseDTO> obtenerPorFecha(LocalDate fechaPedido) {
    if (fechaPedido == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha del pedido es obligatoria");
    }
    return pedidoRepository.findByFechaPedido(fechaPedido)
        .stream()
        .map(this::convertirADto)
        .toList();
  }

  @Override
  public PedidoResponseDTO crear(PedidoRequestDTO request) {
    validarSolicitud(request);
    // se valido que un usuario normal solo pueda crear pedidos asignados a su propia cuenta
    SecurityUtils.requireAdminOrOwner(request.getUsuarioId());

    Usuario usuario = buscarUsuarioExistente(request.getUsuarioId());
    LocalDate fecha = request.getFechaPedido() != null ? request.getFechaPedido() : LocalDate.now();
    String estadoValido = validarEstado(request.getEstado());

    Pedido nuevoPedido = new Pedido(fecha, estadoValido, usuario);
    Pedido guardado = pedidoRepository.save(nuevoPedido);
    return convertirADto(guardado);
  }

  @Override
  public PedidoResponseDTO actualizar(Integer idPedido, PedidoRequestDTO request) {
    validarSolicitud(request);

    Pedido pedidoExistente = buscarPedidoExistente(idPedido);
    Usuario usuario = buscarUsuarioExistente(request.getUsuarioId());
    String estadoValido = validarEstado(request.getEstado());

    if (request.getFechaPedido() != null) {
      pedidoExistente.setFechaPedido(request.getFechaPedido());
    }
    pedidoExistente.setEstado(estadoValido);
    pedidoExistente.setUsuario(usuario);

    Pedido actualizado = pedidoRepository.save(pedidoExistente);
    return convertirADto(actualizado);
  }

  @Override
  public PedidoResponseDTO actualizarEstado(Integer idPedido, String estado) {
    Pedido pedidoExistente = buscarPedidoExistente(idPedido);
    pedidoExistente.setEstado(validarEstado(estado));

    Pedido actualizado = pedidoRepository.save(pedidoExistente);
    return convertirADto(actualizado);
  }

  @Override
  public void eliminar(Integer idPedido) {
    Pedido pedidoExistente = buscarPedidoExistente(idPedido);
    if (!detallePedidoRepository.findByPedidoIdPedido(idPedido).isEmpty()) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "No se puede eliminar un pedido que tiene detalles asociados");
    }
    pedidoRepository.delete(pedidoExistente);
  }

  // valida que los campos obligatorios vengan informados
  private void validarSolicitud(PedidoRequestDTO request) {
    if (request == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del pedido son obligatorios");
    }
    // se agrego la validacion de identificadores menores o iguales a cero para mantener consistencia con los demas servicios del proyecto
    if (request.getUsuarioId() == null || request.getUsuarioId() <= 0) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El id de usuario es obligatorio y debe ser mayor a cero");
    }
  }

  // valida que el estado no este vacio ni supere el limite de columna
  private String validarEstado(String estado) {
    if (estado == null || estado.trim().isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado del pedido es obligatorio");
    }
    String limpio = estado.trim();
    if (limpio.length() > MAX_ESTADO_LENGTH) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado no puede exceder 45 caracteres");
    }
    return limpio;
  }

  // busca el pedido en base de datos o lanza error si no existe
  private Pedido buscarPedidoExistente(Integer idPedido) {
    // se agrego la validacion de identificadores menores o iguales a cero para mantener consistencia con los demas servicios del proyecto
    if (idPedido == null || idPedido <= 0) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El id del pedido es obligatorio y debe ser mayor a cero");
    }
    return pedidoRepository.findById(idPedido)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado"));
  }

  // verifica que el usuario asociado exista en base de datos sin depender de otro repositorio
  private Usuario buscarUsuarioExistente(Integer usuarioId) {
    Usuario usuario = entityManager.find(Usuario.class, usuarioId);
    if (usuario == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
    }
    return usuario;
  }

  // convierte la entidad pedido al objeto de respuesta
  private PedidoResponseDTO convertirADto(Pedido pedido) {
    Integer usuarioId = pedido.getUsuario() != null ? pedido.getUsuario().getId() : null;
    return new PedidoResponseDTO(
        pedido.getIdPedido(),
        pedido.getFechaPedido(),
        pedido.getEstado(),
        usuarioId
    );
  }
}
