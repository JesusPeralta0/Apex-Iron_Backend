package com.apexiron.ecommerce.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.CheckoutItemRequestDTO;
import com.apexiron.ecommerce.dto.CheckoutRequestDTO;
import com.apexiron.ecommerce.dto.CheckoutResponseDTO;
import com.apexiron.ecommerce.dto.DetallePedidoResponseDTO;
import com.apexiron.ecommerce.dto.PedidoRequestDTO;
import com.apexiron.ecommerce.dto.PedidoResponseDTO;
import com.apexiron.ecommerce.model.DetallePedido;
import com.apexiron.ecommerce.model.Pedido;
import com.apexiron.ecommerce.model.Producto;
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
  private static final int MAX_METODO_PAGO_LENGTH = 45;
  private static final int MAX_NOMBRE_ENVIO_LENGTH = 100;
  private static final int MAX_DIRECCION_ENVIO_LENGTH = 255;
  private static final int MAX_REFERENCIA_PAGO_LENGTH = 45;
  private static final Pattern TELEFONO_PATTERN = Pattern.compile("^\\d{10}$");
  private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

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
    return convertirListaADto(pedidoRepository.findAll());
  }

  @Override
  @Transactional(readOnly = true)
  public PedidoResponseDTO obtenerPorId(Integer idPedido) {
    Pedido pedido = buscarPedidoExistente(idPedido);
    // se valido la propiedad del pedido para evitar que un cliente consulte pedidos de otro usuario
    Integer propietarioId = pedido.getUsuario() != null ? pedido.getUsuario().getId() : null;
    SecurityUtils.requireAdminOrOwner(propietarioId);
    return convertirADto(pedido, calcularTotalPedido(pedido.getIdPedido()));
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
    return convertirListaADto(pedidoRepository.findByUsuario_Id(usuarioId));
  }

  @Override
  @Transactional(readOnly = true)
  public List<PedidoResponseDTO> obtenerPorEstado(String estado) {
    String estadoValido = validarEstado(estado);
    return convertirListaADto(pedidoRepository.findByEstado(estadoValido));
  }

  @Override
  @Transactional(readOnly = true)
  public List<PedidoResponseDTO> obtenerPorFecha(LocalDate fechaPedido) {
    if (fechaPedido == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha del pedido es obligatoria");
    }
    return convertirListaADto(pedidoRepository.findByFechaPedido(fechaPedido));
  }

  @Override
  public PedidoResponseDTO crear(PedidoRequestDTO request) {
    validarSolicitud(request);
    // se valido que un usuario normal solo pueda crear pedidos asignados a su propia cuenta
    SecurityUtils.requireAdminOrOwner(request.getUsuarioId());

    Usuario usuario = buscarUsuarioExistente(request.getUsuarioId());
    LocalDate fecha = request.getFechaPedido() != null ? request.getFechaPedido() : LocalDate.now();
    String estadoValido = validarEstado(request.getEstado());

    String metodoPago = validarTextoOpcional(request.getMetodoPago(), "método de pago", MAX_METODO_PAGO_LENGTH);
    String nombreEnvio = validarTextoOpcional(request.getNombreEnvio(), "nombre de envío", MAX_NOMBRE_ENVIO_LENGTH);
    String telefonoEnvio = validarTelefonoOpcional(request.getTelefonoEnvio());
    String direccionEnvio = validarTextoOpcional(request.getDireccionEnvio(), "dirección de envío", MAX_DIRECCION_ENVIO_LENGTH);
    String referenciaPago = validarTextoOpcional(request.getReferenciaPago(), "referencia de pago", MAX_REFERENCIA_PAGO_LENGTH);

    Pedido nuevoPedido = new Pedido(
        fecha,
        estadoValido,
        usuario,
        metodoPago,
        nombreEnvio,
        telefonoEnvio,
        direccionEnvio,
        referenciaPago);
    Pedido guardado = pedidoRepository.save(nuevoPedido);
    return convertirADto(guardado, CERO);
  }

  @Override
  public CheckoutResponseDTO realizarCheckout(CheckoutRequestDTO request) {
    if (request == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del checkout son obligatorios");
    }
    if (request.getItems() == null || request.getItems().isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El carrito debe contener al menos un producto");
    }

    Integer usuarioId = request.getUsuarioId();
    if (usuarioId == null) {
      usuarioId = SecurityUtils.requireAuthenticatedUser().id();
    } else if (usuarioId <= 0) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El id de usuario debe ser mayor a cero");
    }
    SecurityUtils.requireAdminOrOwner(usuarioId);

    Usuario usuario = buscarUsuarioExistente(usuarioId);
    LocalDate fecha = request.getFechaPedido() != null ? request.getFechaPedido() : LocalDate.now();
    String estadoValido = validarEstado(request.getEstado());

    String metodoPago = validarTextoOpcional(request.getMetodoPago(), "método de pago", MAX_METODO_PAGO_LENGTH);
    String nombreEnvio = validarTextoOpcional(request.getNombreEnvio(), "nombre de envío", MAX_NOMBRE_ENVIO_LENGTH);
    String telefonoEnvio = validarTelefonoOpcional(request.getTelefonoEnvio());
    String direccionEnvio = validarTextoOpcional(request.getDireccionEnvio(), "dirección de envío", MAX_DIRECCION_ENVIO_LENGTH);
    String referenciaPago = validarTextoOpcional(request.getReferenciaPago(), "referencia de pago", MAX_REFERENCIA_PAGO_LENGTH);

    // valida todos los items antes de persistir el pedido
    for (CheckoutItemRequestDTO item : request.getItems()) {
      if (item == null || item.getIdProducto() == null || item.getIdProducto() <= 0) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Todos los productos del carrito deben tener un ID válido");
      }
      if (item.getCantidad() == null || item.getCantidad() <= 0) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad de cada producto debe ser mayor a cero");
      }
    }

    Pedido pedidoGuardado = pedidoRepository.save(new Pedido(
        fecha,
        estadoValido,
        usuario,
        metodoPago,
        nombreEnvio,
        telefonoEnvio,
        direccionEnvio,
        referenciaPago));

    List<DetallePedidoResponseDTO> detallesDto = new ArrayList<>();
    BigDecimal totalPedido = CERO;

    for (CheckoutItemRequestDTO item : request.getItems()) {
      Producto producto = entityManager.find(Producto.class, item.getIdProducto());
      if (producto == null) {
        throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Producto no encontrado con ID: " + item.getIdProducto());
      }
      int stockDisponible = producto.getStock() != null ? producto.getStock() : 0;
      if (stockDisponible < item.getCantidad()) {
        // al lanzar excepcion dentro de @Transactional se revierte todo el checkout automaticamente
        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Stock insuficiente para '" + producto.getNombre() + "'. Disponible: " + stockDisponible);
      }

      producto.setStock(stockDisponible - item.getCantidad());
      entityManager.merge(producto);

      BigDecimal precioUnitario = producto.getPrecio().setScale(2, RoundingMode.HALF_UP);
      BigDecimal subtotal = precioUnitario
          .multiply(BigDecimal.valueOf(item.getCantidad()))
          .setScale(2, RoundingMode.HALF_UP);

      DetallePedido detalle = new DetallePedido();
      detalle.setPedido(pedidoGuardado);
      detalle.setProducto(producto);
      detalle.setCantidad(item.getCantidad());
      detalle.setPrecioUnitario(precioUnitario);
      detalle.setSubtotal(subtotal);
      DetallePedido detalleGuardado = detallePedidoRepository.save(detalle);

      totalPedido = totalPedido.add(subtotal);
      detallesDto.add(new DetallePedidoResponseDTO(
          detalleGuardado.getIdDetalle(),
          pedidoGuardado.getIdPedido(),
          producto.getIdProducto(),
          producto.getNombre(),
          detalleGuardado.getCantidad(),
          detalleGuardado.getPrecioUnitario(),
          detalleGuardado.getSubtotal()));
    }

    return new CheckoutResponseDTO(convertirADto(pedidoGuardado, totalPedido), detallesDto);
  }

  @Override
  public PedidoResponseDTO actualizar(Integer idPedido, PedidoRequestDTO request) {
    validarSolicitud(request);

    Pedido pedidoExistente = buscarPedidoExistente(idPedido);
    Usuario usuario = buscarUsuarioExistente(request.getUsuarioId());
    String estadoValido = validarEstado(request.getEstado());

    String metodoPago = validarTextoOpcional(request.getMetodoPago(), "método de pago", MAX_METODO_PAGO_LENGTH);
    String nombreEnvio = validarTextoOpcional(request.getNombreEnvio(), "nombre de envío", MAX_NOMBRE_ENVIO_LENGTH);
    String telefonoEnvio = validarTelefonoOpcional(request.getTelefonoEnvio());
    String direccionEnvio = validarTextoOpcional(request.getDireccionEnvio(), "dirección de envío", MAX_DIRECCION_ENVIO_LENGTH);
    String referenciaPago = validarTextoOpcional(request.getReferenciaPago(), "referencia de pago", MAX_REFERENCIA_PAGO_LENGTH);

    if (request.getFechaPedido() != null) {
      pedidoExistente.setFechaPedido(request.getFechaPedido());
    }
    pedidoExistente.setEstado(estadoValido);
    pedidoExistente.setUsuario(usuario);
    pedidoExistente.setMetodoPago(metodoPago);
    pedidoExistente.setNombreEnvio(nombreEnvio);
    pedidoExistente.setTelefonoEnvio(telefonoEnvio);
    pedidoExistente.setDireccionEnvio(direccionEnvio);
    pedidoExistente.setReferenciaPago(referenciaPago);

    Pedido actualizado = pedidoRepository.save(pedidoExistente);
    return convertirADto(actualizado, calcularTotalPedido(actualizado.getIdPedido()));
  }

  @Override
  public PedidoResponseDTO actualizarEstado(Integer idPedido, String estado) {
    Pedido pedidoExistente = buscarPedidoExistente(idPedido);
    pedidoExistente.setEstado(validarEstado(estado));

    Pedido actualizado = pedidoRepository.save(pedidoExistente);
    return convertirADto(actualizado, calcularTotalPedido(actualizado.getIdPedido()));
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

  private String validarTextoOpcional(String valor, String campo, int maximo) {
    if (valor == null || valor.isBlank()) {
      return null;
    }
    String limpio = valor.trim();
    if (limpio.length() > maximo) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "El campo " + campo + " no puede exceder " + maximo + " caracteres");
    }
    return limpio;
  }

  private String validarTelefonoOpcional(String telefono) {
    if (telefono == null || telefono.isBlank()) {
      return null;
    }
    String limpio = telefono.trim();
    if (!TELEFONO_PATTERN.matcher(limpio).matches()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "El teléfono de envío debe contener exactamente 10 dígitos numéricos");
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

  private BigDecimal calcularTotalPedido(Integer idPedido) {
    if (idPedido == null) {
      return CERO;
    }
    BigDecimal suma = detallePedidoRepository.sumarSubtotalPorPedido(idPedido);
    return normalizarTotal(suma);
  }

  private List<PedidoResponseDTO> convertirListaADto(List<Pedido> pedidos) {
    if (pedidos == null || pedidos.isEmpty()) {
      return List.of();
    }
    List<Integer> ids = pedidos.stream()
        .map(Pedido::getIdPedido)
        .filter(Objects::nonNull)
        .toList();

    Map<Integer, BigDecimal> totalesPorPedido = new HashMap<>();
    if (!ids.isEmpty()) {
      List<Object[]> filas = detallePedidoRepository.sumarSubtotalesPorPedidos(ids);
      if (filas != null) {
        for (Object[] fila : filas) {
          if (fila != null && fila.length >= 2 && fila[0] instanceof Number idNum) {
            BigDecimal total = fila[1] instanceof BigDecimal bd ? bd : CERO;
            totalesPorPedido.put(idNum.intValue(), normalizarTotal(total));
          }
        }
      }
    }

    return pedidos.stream()
        .map(p -> convertirADto(p, totalesPorPedido.getOrDefault(p.getIdPedido(), CERO)))
        .toList();
  }

  private BigDecimal normalizarTotal(BigDecimal monto) {
    return monto != null ? monto.setScale(2, RoundingMode.HALF_UP) : CERO;
  }

  // convierte la entidad pedido al objeto de respuesta
  private PedidoResponseDTO convertirADto(Pedido pedido, BigDecimal total) {
    Integer usuarioId = pedido.getUsuario() != null ? pedido.getUsuario().getId() : null;
    return new PedidoResponseDTO(
        pedido.getIdPedido(),
        pedido.getFechaPedido(),
        pedido.getEstado(),
        usuarioId,
        pedido.getMetodoPago(),
        pedido.getNombreEnvio(),
        pedido.getTelefonoEnvio(),
        pedido.getDireccionEnvio(),
        pedido.getReferenciaPago(),
        normalizarTotal(total)
    );
  }
}
