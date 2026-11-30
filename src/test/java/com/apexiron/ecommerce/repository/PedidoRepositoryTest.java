package com.apexiron.ecommerce.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import com.apexiron.ecommerce.model.Pedido;
import com.apexiron.ecommerce.model.Usuario;

@DataJpaTest
class PedidoRepositoryTest {

  @Autowired
  private PedidoRepository pedidoRepository;

  @Autowired
  private TestEntityManager entityManager;

  private Usuario usuarioUno;
  private Usuario usuarioDos;

  @BeforeEach
  void setUp() {
    usuarioUno = entityManager.persistAndFlush(new Usuario(
        "Carlos", "Estrada", "carlos@apexiron.com", "pass123",
        "5551112222", "Av. Principal 10"));
    usuarioDos = entityManager.persistAndFlush(new Usuario(
        "Ana", "Lopez", "ana@apexiron.com", "pass456",
        "5553334444", "Calle Secundaria 20"));
  }

  @Test
  @DisplayName("Guarda un pedido y lo recupera por id con su usuario asociado")
  void guardarYBuscarPorId() {
    LocalDate fecha = LocalDate.of(2026, 11, 29);
    Pedido pedido = new Pedido(fecha, "PENDIENTE", usuarioUno);

    Pedido guardado = pedidoRepository.saveAndFlush(pedido);
    entityManager.clear();

    assertNotNull(guardado.getIdPedido());

    Optional<Pedido> encontrado = pedidoRepository.findById(guardado.getIdPedido());
    assertTrue(encontrado.isPresent());
    assertEquals(fecha, encontrado.get().getFechaPedido());
    assertEquals("PENDIENTE", encontrado.get().getEstado());
    assertEquals(usuarioUno.getId(), encontrado.get().getUsuario().getId());
  }

  @Test
  @DisplayName("findByUsuario_Id devuelve solo los pedidos del usuario solicitado")
  void findByUsuarioIdFiltraCorrectamente() {
    pedidoRepository.save(new Pedido(LocalDate.of(2026, 11, 28), "PENDIENTE", usuarioUno));
    pedidoRepository.save(new Pedido(LocalDate.of(2026, 11, 29), "ENVIADO", usuarioUno));
    pedidoRepository.save(new Pedido(LocalDate.of(2026, 11, 29), "PENDIENTE", usuarioDos));
    pedidoRepository.flush();

    List<Pedido> pedidosUsuarioUno = pedidoRepository.findByUsuario_Id(usuarioUno.getId());
    List<Pedido> pedidosUsuarioInexistente = pedidoRepository.findByUsuario_Id(99999);

    assertEquals(2, pedidosUsuarioUno.size());
    assertTrue(pedidosUsuarioUno.stream()
        .allMatch(p -> p.getUsuario().getId().equals(usuarioUno.getId())));
    assertTrue(pedidosUsuarioInexistente.isEmpty());
  }

  @Test
  @DisplayName("findByEstado devuelve solo los pedidos con el estado indicado")
  void findByEstadoFiltraCorrectamente() {
    pedidoRepository.save(new Pedido(LocalDate.of(2026, 11, 28), "PENDIENTE", usuarioUno));
    pedidoRepository.save(new Pedido(LocalDate.of(2026, 11, 29), "ENVIADO", usuarioUno));
    pedidoRepository.save(new Pedido(LocalDate.of(2026, 11, 29), "PENDIENTE", usuarioDos));
    pedidoRepository.flush();

    List<Pedido> pendientes = pedidoRepository.findByEstado("PENDIENTE");
    List<Pedido> cancelados = pedidoRepository.findByEstado("CANCELADO");

    assertEquals(2, pendientes.size());
    assertTrue(pendientes.stream().allMatch(p -> "PENDIENTE".equals(p.getEstado())));
    assertTrue(cancelados.isEmpty());
  }

  @Test
  @DisplayName("findByFechaPedido devuelve solo los pedidos de la fecha indicada")
  void findByFechaPedidoFiltraCorrectamente() {
    LocalDate fechaObjetivo = LocalDate.of(2026, 11, 29);
    LocalDate otraFecha = LocalDate.of(2026, 11, 25);

    pedidoRepository.save(new Pedido(fechaObjetivo, "PENDIENTE", usuarioUno));
    pedidoRepository.save(new Pedido(fechaObjetivo, "PAGADO", usuarioDos));
    pedidoRepository.save(new Pedido(otraFecha, "ENTREGADO", usuarioUno));
    pedidoRepository.flush();

    List<Pedido> encontrados = pedidoRepository.findByFechaPedido(fechaObjetivo);
    List<Pedido> sinResultados = pedidoRepository.findByFechaPedido(LocalDate.of(2025, 1, 1));

    assertEquals(2, encontrados.size());
    assertTrue(encontrados.stream().allMatch(p -> fechaObjetivo.equals(p.getFechaPedido())));
    assertTrue(sinResultados.isEmpty());
  }

  @Test
  @DisplayName("Actualiza estado, fecha y usuario de un pedido existente")
  void actualizarPedido() {
    Pedido guardado = pedidoRepository.saveAndFlush(
        new Pedido(LocalDate.of(2026, 11, 20), "PENDIENTE", usuarioUno));

    LocalDate nuevaFecha = LocalDate.of(2026, 11, 29);
    guardado.setFechaPedido(nuevaFecha);
    guardado.setEstado("ENTREGADO");
    guardado.setUsuario(usuarioDos);
    pedidoRepository.saveAndFlush(guardado);
    entityManager.clear();

    Pedido recargado = pedidoRepository.findById(guardado.getIdPedido()).orElseThrow();
    assertEquals(nuevaFecha, recargado.getFechaPedido());
    assertEquals("ENTREGADO", recargado.getEstado());
    assertEquals(usuarioDos.getId(), recargado.getUsuario().getId());
  }

  @Test
  @DisplayName("Eliminar un pedido lo borra de la tabla sin eliminar al usuario asociado")
  void eliminarPedidoMantieneUsuario() {
    Pedido guardado = pedidoRepository.saveAndFlush(
        new Pedido(LocalDate.of(2026, 11, 29), "PENDIENTE", usuarioUno));
    Integer idPedido = guardado.getIdPedido();

    pedidoRepository.delete(guardado);
    pedidoRepository.flush();
    entityManager.clear();

    assertFalse(pedidoRepository.findById(idPedido).isPresent());
    assertNotNull(entityManager.find(Usuario.class, usuarioUno.getId()));
  }

  @Test
  @DisplayName("Falla al guardar pedido con estado nulo por restriccion not-null")
  void guardarConEstadoNuloLanzaExcepcion() {
    Pedido invalido = new Pedido(LocalDate.of(2026, 11, 29), null, usuarioUno);

    assertThrows(DataIntegrityViolationException.class,
        () -> pedidoRepository.saveAndFlush(invalido));
  }

  @Test
  @DisplayName("Falla al guardar pedido con fecha nula por restriccion not-null")
  void guardarConFechaNulaLanzaExcepcion() {
    Pedido invalido = new Pedido(null, "PENDIENTE", usuarioUno);

    assertThrows(DataIntegrityViolationException.class,
        () -> pedidoRepository.saveAndFlush(invalido));
  }

  @Test
  @DisplayName("Falla al guardar pedido sin usuario por restriccion de llave foranea not-null")
  void guardarSinUsuarioLanzaExcepcion() {
    Pedido invalido = new Pedido(LocalDate.of(2026, 11, 29), "PENDIENTE", null);

    assertThrows(DataIntegrityViolationException.class,
        () -> pedidoRepository.saveAndFlush(invalido));
  }
}
