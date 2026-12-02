package com.apexiron.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.PedidoRequestDTO;
import com.apexiron.ecommerce.dto.PedidoResponseDTO;
import com.apexiron.ecommerce.model.DetallePedido;
import com.apexiron.ecommerce.model.Pedido;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.DetallePedidoRepository;
import com.apexiron.ecommerce.repository.PedidoRepository;

import jakarta.persistence.EntityManager;

@ExtendWith(MockitoExtension.class)
class PedidoServiceImplTest {

  @Mock
  private PedidoRepository pedidoRepository;

  @Mock
  private DetallePedidoRepository detallePedidoRepository;

  @Mock
  private EntityManager entityManager;

  @InjectMocks
  private PedidoServiceImpl pedidoService;

  private Usuario usuarioUno;
  private Usuario usuarioDos;

  @BeforeEach
  void setUp() {
    usuarioUno = crearUsuarioConId(1);
    usuarioDos = crearUsuarioConId(2);
  }

  @Test
  @DisplayName("obtenerTodos devuelve todos los pedidos convertidos a DTO")
  void obtenerTodosDevuelveListaMapeada() {
    Pedido p1 = crearPedido(10, LocalDate.of(2026, 11, 28), "PENDIENTE", usuarioUno);
    Pedido p2 = crearPedido(11, LocalDate.of(2026, 11, 29), "ENVIADO", usuarioDos);
    when(pedidoRepository.findAll()).thenReturn(List.of(p1, p2));

    List<PedidoResponseDTO> resultado = pedidoService.obtenerTodos();

    assertEquals(2, resultado.size());
    assertEquals(10, resultado.get(0).getIdPedido());
    assertEquals("PENDIENTE", resultado.get(0).getEstado());
    assertEquals(1, resultado.get(0).getUsuarioId());
    assertEquals(11, resultado.get(1).getIdPedido());
    assertEquals("ENVIADO", resultado.get(1).getEstado());
    assertEquals(2, resultado.get(1).getUsuarioId());
    verify(pedidoRepository).findAll();
  }

  @Test
  @DisplayName("obtenerTodos maneja pedidos cuyo usuario sea null dejando usuarioId en null")
  void obtenerTodosConUsuarioNull() {
    Pedido pedidoSinUsuario = crearPedido(12, LocalDate.of(2026, 11, 29), "PENDIENTE", null);
    when(pedidoRepository.findAll()).thenReturn(List.of(pedidoSinUsuario));

    List<PedidoResponseDTO> resultado = pedidoService.obtenerTodos();

    assertEquals(1, resultado.size());
    assertNull(resultado.get(0).getUsuarioId());
  }

  @Test
  @DisplayName("obtenerPorId devuelve el DTO cuando el pedido existe")
  void obtenerPorIdExitoso() {
    Pedido pedido = crearPedido(5, LocalDate.of(2026, 11, 29), "PAGADO", usuarioUno);
    when(pedidoRepository.findById(5)).thenReturn(Optional.of(pedido));

    PedidoResponseDTO dto = pedidoService.obtenerPorId(5);

    assertEquals(5, dto.getIdPedido());
    assertEquals(LocalDate.of(2026, 11, 29), dto.getFechaPedido());
    assertEquals("PAGADO", dto.getEstado());
    assertEquals(1, dto.getUsuarioId());
  }

  @Test
  @DisplayName("obtenerPorId lanza 400 BAD_REQUEST cuando idPedido es null")
  void obtenerPorIdNuloLanzaBadRequest() {
    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> pedidoService.obtenerPorId(null));

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    verifyNoInteractions(pedidoRepository);
  }

  @Test
  @DisplayName("obtenerPorId lanza 404 NOT_FOUND cuando el pedido no existe")
  void obtenerPorIdNoEncontradoLanzaNotFound() {
    when(pedidoRepository.findById(99)).thenReturn(Optional.empty());

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> pedidoService.obtenerPorId(99));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
  }

  @Test
  @DisplayName("obtenerPorUsuario devuelve los pedidos del usuario solicitado")
  void obtenerPorUsuarioExitoso() {
    Pedido pedido = crearPedido(3, LocalDate.of(2026, 11, 29), "PENDIENTE", usuarioUno);
    when(pedidoRepository.findByUsuario_Id(1)).thenReturn(List.of(pedido));

    List<PedidoResponseDTO> resultado = pedidoService.obtenerPorUsuario(1);

    assertEquals(1, resultado.size());
    assertEquals(3, resultado.get(0).getIdPedido());
    assertEquals(1, resultado.get(0).getUsuarioId());
    verify(pedidoRepository).findByUsuario_Id(1);
  }

  @Test
  @DisplayName("obtenerPorUsuario lanza 400 BAD_REQUEST cuando usuarioId es null")
  void obtenerPorUsuarioNuloLanzaBadRequest() {
    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> pedidoService.obtenerPorUsuario(null));

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    verifyNoInteractions(pedidoRepository);
  }

  @Test
  @DisplayName("obtenerPorEstado recorta espacios del estado y consulta el repositorio")
  void obtenerPorEstadoRecortaEspaciosYConsulta() {
    Pedido pedido = crearPedido(8, LocalDate.of(2026, 11, 29), "ENVIADO", usuarioUno);
    when(pedidoRepository.findByEstado("ENVIADO")).thenReturn(List.of(pedido));

    List<PedidoResponseDTO> resultado = pedidoService.obtenerPorEstado("  ENVIADO  ");

    assertEquals(1, resultado.size());
    assertEquals("ENVIADO", resultado.get(0).getEstado());
    verify(pedidoRepository).findByEstado("ENVIADO");
  }

  @Test
  @DisplayName("obtenerPorEstado lanza 400 BAD_REQUEST si el estado esta vacio o excede 45 caracteres")
  void obtenerPorEstadoInvalidoLanzaBadRequest() {
    ResponseStatusException exVacio = assertThrows(
        ResponseStatusException.class, () -> pedidoService.obtenerPorEstado("   "));
    assertEquals(HttpStatus.BAD_REQUEST, exVacio.getStatusCode());

    String estadoLargo = "A".repeat(46);
    ResponseStatusException exLargo = assertThrows(
        ResponseStatusException.class, () -> pedidoService.obtenerPorEstado(estadoLargo));
    assertEquals(HttpStatus.BAD_REQUEST, exLargo.getStatusCode());

    verifyNoInteractions(pedidoRepository);
  }

  @Test
  @DisplayName("crear guarda un pedido valido con fecha proporcionada y estado recortado")
  void crearExitosoConFechaExplicita() {
    LocalDate fecha = LocalDate.of(2026, 11, 29);
    PedidoRequestDTO request = new PedidoRequestDTO(fecha, "  PENDIENTE  ", 1);

    when(entityManager.find(Usuario.class, 1)).thenReturn(usuarioUno);
    when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> {
      Pedido p = invocation.getArgument(0);
      p.setIdPedido(100);
      return p;
    });

    PedidoResponseDTO respuesta = pedidoService.crear(request);

    ArgumentCaptor<Pedido> captor = ArgumentCaptor.forClass(Pedido.class);
    verify(pedidoRepository).save(captor.capture());

    assertEquals(fecha, captor.getValue().getFechaPedido());
    assertEquals("PENDIENTE", captor.getValue().getEstado());
    assertEquals(usuarioUno, captor.getValue().getUsuario());

    assertEquals(100, respuesta.getIdPedido());
    assertEquals(fecha, respuesta.getFechaPedido());
    assertEquals("PENDIENTE", respuesta.getEstado());
    assertEquals(1, respuesta.getUsuarioId());
  }

  @Test
  @DisplayName("crear asigna la fecha actual cuando fechaPedido viene null")
  void crearAsignaFechaActualPorDefecto() {
    PedidoRequestDTO request = new PedidoRequestDTO(null, "PENDIENTE", 1);
    LocalDate hoy = LocalDate.now();

    when(entityManager.find(Usuario.class, 1)).thenReturn(usuarioUno);
    when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> {
      Pedido p = invocation.getArgument(0);
      p.setIdPedido(101);
      return p;
    });

    PedidoResponseDTO respuesta = pedidoService.crear(request);

    assertNotNull(respuesta.getFechaPedido());
    assertTrue(!respuesta.getFechaPedido().isBefore(hoy));
    assertEquals(101, respuesta.getIdPedido());
  }

  @Test
  @DisplayName("crear lanza 400 BAD_REQUEST cuando request es null o falta usuarioId")
  void crearConSolicitudInvalidaLanzaBadRequest() {
    ResponseStatusException exNull = assertThrows(
        ResponseStatusException.class, () -> pedidoService.crear(null));
    assertEquals(HttpStatus.BAD_REQUEST, exNull.getStatusCode());

    PedidoRequestDTO sinUsuario = new PedidoRequestDTO(LocalDate.now(), "PENDIENTE", null);
    ResponseStatusException exSinUsuario = assertThrows(
        ResponseStatusException.class, () -> pedidoService.crear(sinUsuario));
    assertEquals(HttpStatus.BAD_REQUEST, exSinUsuario.getStatusCode());

    verifyNoInteractions(pedidoRepository);
  }

  @Test
  @DisplayName("crear lanza 404 NOT_FOUND cuando el usuario no existe")
  void crearConUsuarioInexistenteLanzaNotFound() {
    PedidoRequestDTO request = new PedidoRequestDTO(LocalDate.now(), "PENDIENTE", 999);
    when(entityManager.find(Usuario.class, 999)).thenReturn(null);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> pedidoService.crear(request));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    verify(pedidoRepository, never()).save(any());
  }

  @Test
  @DisplayName("crear lanza 400 BAD_REQUEST cuando el estado es invalido")
  void crearConEstadoInvalidoLanzaBadRequest() {
    PedidoRequestDTO request = new PedidoRequestDTO(LocalDate.now(), " ", 1);
    when(entityManager.find(Usuario.class, 1)).thenReturn(usuarioUno);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> pedidoService.crear(request));

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    verify(pedidoRepository, never()).save(any());
  }

  @Test
  @DisplayName("actualizar modifica fecha, estado y usuario cuando todos vienen informados")
  void actualizarTodosLosCampos() {
    Pedido existente = crearPedido(20, LocalDate.of(2026, 11, 1), "PENDIENTE", usuarioUno);
    LocalDate nuevaFecha = LocalDate.of(2026, 11, 29);
    PedidoRequestDTO request = new PedidoRequestDTO(nuevaFecha, "  ENVIADO ", 2);

    when(pedidoRepository.findById(20)).thenReturn(Optional.of(existente));
    when(entityManager.find(Usuario.class, 2)).thenReturn(usuarioDos);
    when(pedidoRepository.save(existente)).thenReturn(existente);

    PedidoResponseDTO respuesta = pedidoService.actualizar(20, request);

    assertEquals(20, respuesta.getIdPedido());
    assertEquals(nuevaFecha, respuesta.getFechaPedido());
    assertEquals("ENVIADO", respuesta.getEstado());
    assertEquals(2, respuesta.getUsuarioId());
    verify(pedidoRepository).save(existente);
  }

  @Test
  @DisplayName("actualizar conserva la fecha original cuando fechaPedido en request es null")
  void actualizarConservaFechaOriginalSiVieneNull() {
    LocalDate fechaOriginal = LocalDate.of(2026, 11, 10);
    Pedido existente = crearPedido(21, fechaOriginal, "PENDIENTE", usuarioUno);
    PedidoRequestDTO request = new PedidoRequestDTO(null, "PAGADO", 1);

    when(pedidoRepository.findById(21)).thenReturn(Optional.of(existente));
    when(entityManager.find(Usuario.class, 1)).thenReturn(usuarioUno);
    when(pedidoRepository.save(existente)).thenReturn(existente);

    PedidoResponseDTO respuesta = pedidoService.actualizar(21, request);

    assertEquals(fechaOriginal, respuesta.getFechaPedido());
    assertEquals("PAGADO", respuesta.getEstado());
  }

  @Test
  @DisplayName("actualizar lanza 404 NOT_FOUND cuando el pedido o el usuario no existen")
  void actualizarNoEncontradoLanzaNotFound() {
    PedidoRequestDTO request = new PedidoRequestDTO(LocalDate.now(), "PAGADO", 1);
    when(pedidoRepository.findById(404)).thenReturn(Optional.empty());

    ResponseStatusException exPedido = assertThrows(
        ResponseStatusException.class, () -> pedidoService.actualizar(404, request));
    assertEquals(HttpStatus.NOT_FOUND, exPedido.getStatusCode());

    Pedido existente = crearPedido(22, LocalDate.now(), "PENDIENTE", usuarioUno);
    when(pedidoRepository.findById(22)).thenReturn(Optional.of(existente));
    when(entityManager.find(Usuario.class, 1)).thenReturn(null);

    ResponseStatusException exUsuario = assertThrows(
        ResponseStatusException.class, () -> pedidoService.actualizar(22, request));
    assertEquals(HttpStatus.NOT_FOUND, exUsuario.getStatusCode());
  }

  @Test
  @DisplayName("actualizarEstado actualiza solo el estado recortando espacios")
  void actualizarEstadoExitoso() {
    LocalDate fechaOriginal = LocalDate.of(2026, 11, 15);
    Pedido existente = crearPedido(30, fechaOriginal, "PENDIENTE", usuarioUno);

    when(pedidoRepository.findById(30)).thenReturn(Optional.of(existente));
    when(pedidoRepository.save(existente)).thenReturn(existente);

    PedidoResponseDTO respuesta = pedidoService.actualizarEstado(30, "  ENTREGADO ");

    assertEquals(30, respuesta.getIdPedido());
    assertEquals(fechaOriginal, respuesta.getFechaPedido());
    assertEquals("ENTREGADO", respuesta.getEstado());
    assertEquals(1, respuesta.getUsuarioId());
    verify(pedidoRepository).save(existente);
  }

  @Test
  @DisplayName("actualizarEstado valida estado de exactamente 45 caracteres como permitido y 46 como invalido")
  void actualizarEstadoLimiteCaracteres() {
    Pedido existente = crearPedido(31, LocalDate.of(2026, 11, 15), "PENDIENTE", usuarioUno);
    when(pedidoRepository.findById(31)).thenReturn(Optional.of(existente));
    when(pedidoRepository.save(existente)).thenReturn(existente);

    String limiteExacto = "E".repeat(45);
    PedidoResponseDTO valido = pedidoService.actualizarEstado(31, limiteExacto);
    assertEquals(limiteExacto, valido.getEstado());

    String excedido = "E".repeat(46);
    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> pedidoService.actualizarEstado(31, excedido));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
  }

  @Test
  @DisplayName("obtenerPorFecha devuelve los pedidos de la fecha solicitada y rechaza fecha nula")
  void obtenerPorFecha() {
    LocalDate fecha = LocalDate.of(2026, 11, 29);
    Pedido pedido = crearPedido(9, fecha, "PENDIENTE", usuarioUno);
    when(pedidoRepository.findByFechaPedido(fecha)).thenReturn(List.of(pedido));

    List<PedidoResponseDTO> resultado = pedidoService.obtenerPorFecha(fecha);
    assertEquals(1, resultado.size());
    assertEquals(fecha, resultado.get(0).getFechaPedido());

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> pedidoService.obtenerPorFecha(null));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
  }

  @Test
  @DisplayName("eliminar borra el pedido existente del repositorio cuando no tiene detalles")
  void eliminarExitoso() {
    Pedido existente = crearPedido(50, LocalDate.of(2026, 11, 29), "CANCELADO", usuarioUno);
    when(pedidoRepository.findById(50)).thenReturn(Optional.of(existente));
    when(detallePedidoRepository.findByPedidoIdPedido(50)).thenReturn(List.of());

    pedidoService.eliminar(50);

    verify(pedidoRepository).delete(existente);
  }

  @Test
  @DisplayName("eliminar lanza 409 CONFLICT si el pedido tiene detalles asociados")
  void eliminarConDetallesLanzaConflict() {
    Pedido existente = crearPedido(51, LocalDate.of(2026, 11, 29), "PENDIENTE", usuarioUno);
    when(pedidoRepository.findById(51)).thenReturn(Optional.of(existente));
    when(detallePedidoRepository.findByPedidoIdPedido(51)).thenReturn(List.of(new DetallePedido()));

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> pedidoService.eliminar(51));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    verify(pedidoRepository, never()).delete(any());
  }

  @Test
  @DisplayName("eliminar lanza 404 NOT_FOUND si el pedido no existe y no llama delete")
  void eliminarInexistenteLanzaNotFound() {
    when(pedidoRepository.findById(999)).thenReturn(Optional.empty());

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> pedidoService.eliminar(999));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    verify(pedidoRepository, never()).delete(any());
  }

  @Test
  @DisplayName("crear guarda los campos opcionales de checkout y rechaza telefonoEnvio invalido")
  void crearConCamposDeCheckoutYValidaciones() {
    PedidoRequestDTO request = new PedidoRequestDTO(
        LocalDate.of(2026, 12, 1),
        "PENDIENTE",
        1,
        "  Pago en OXXO  ",
        "  Carlos Estrada  ",
        "5512345678",
        "  Av. Reforma 100, Col. Juarez  ",
        "  4829 1039 5512 88  ");

    when(entityManager.find(Usuario.class, 1)).thenReturn(usuarioUno);
    when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
      Pedido p = inv.getArgument(0);
      p.setIdPedido(200);
      return p;
    });

    PedidoResponseDTO respuesta = pedidoService.crear(request);

    assertEquals(200, respuesta.getIdPedido());
    assertEquals("Pago en OXXO", respuesta.getMetodoPago());
    assertEquals("Carlos Estrada", respuesta.getNombreEnvio());
    assertEquals("5512345678", respuesta.getTelefonoEnvio());
    assertEquals("Av. Reforma 100, Col. Juarez", respuesta.getDireccionEnvio());
    assertEquals("4829 1039 5512 88", respuesta.getReferenciaPago());
    assertEquals(new BigDecimal("0.00"), respuesta.getTotal());

    PedidoRequestDTO telInvalido = new PedidoRequestDTO(
        LocalDate.of(2026, 12, 1), "PENDIENTE", 1, "SPEI", "Carlos", "12345", "Av. Reforma", "REF-1");
    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class, () -> pedidoService.crear(telInvalido));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
  }

  @Test
  @DisplayName("obtenerPorId y obtenerTodos calculan el total sumando los subtotales de detalle_pedido")
  void calculaTotalDePedidosDesdeDetalles() {
    Pedido p1 = crearPedido(10, LocalDate.of(2026, 12, 1), "PAGADO", usuarioUno);
    Pedido p2 = crearPedido(11, LocalDate.of(2026, 12, 1), "PENDIENTE", usuarioDos);

    when(pedidoRepository.findById(10)).thenReturn(Optional.of(p1));
    when(detallePedidoRepository.sumarSubtotalPorPedido(10)).thenReturn(new BigDecimal("1500.5"));

    PedidoResponseDTO individual = pedidoService.obtenerPorId(10);
    assertEquals(new BigDecimal("1500.50"), individual.getTotal());

    when(pedidoRepository.findAll()).thenReturn(List.of(p1, p2));
    when(detallePedidoRepository.sumarSubtotalesPorPedidos(List.of(10, 11)))
        .thenReturn(List.<Object[]>of(new Object[] {10, new BigDecimal("1500.50")}));

    List<PedidoResponseDTO> lista = pedidoService.obtenerTodos();
    assertEquals(new BigDecimal("1500.50"), lista.get(0).getTotal());
    assertEquals(new BigDecimal("0.00"), lista.get(1).getTotal());
  }

  private Pedido crearPedido(Integer id, LocalDate fecha, String estado, Usuario usuario) {
    Pedido pedido = new Pedido(fecha, estado, usuario);
    pedido.setIdPedido(id);
    return pedido;
  }

  private Usuario crearUsuarioConId(Integer id) {
    Usuario usuario = new Usuario(
        "Usuario" + id, "Apellido", "user" + id + "@apexiron.com", "pwd",
        "555000000" + id, "Direccion " + id);
    try {
      Field field = Usuario.class.getDeclaredField("id");
      field.setAccessible(true);
      field.set(usuario, id);
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException(e);
    }
    return usuario;
  }
}
