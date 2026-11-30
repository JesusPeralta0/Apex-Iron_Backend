package com.apexiron.ecommerce.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import com.apexiron.ecommerce.model.Categoria;
import com.apexiron.ecommerce.model.DetallePedido;
import com.apexiron.ecommerce.model.Pedido;
import com.apexiron.ecommerce.model.Producto;
import com.apexiron.ecommerce.model.Usuario;

@DataJpaTest
class RelacionesEntidadesRepositoryTest {

  @Autowired
  private UsuarioRepository usuarioRepository;

  @Autowired
  private CategoriaRepository categoriaRepository;

  @Autowired
  private ProductoRepository productoRepository;

  @Autowired
  private PedidoRepository pedidoRepository;

  @Autowired
  private DetallePedidoRepository detallePedidoRepository;

  @Autowired
  private TestEntityManager entityManager;

  @Test
  @DisplayName("Persiste cadena completa Usuario -> Pedido -> DetallePedido <- Producto <- Categoria")
  void persisteCadenaCompletaDeRelaciones() {
    Usuario usuario = usuarioRepository.saveAndFlush(new Usuario(
        "Laura", "Gomez", "laura@apexiron.com", "secret255",
        "5559998888", "Av. Reforma 100"));
    assertNotNull(usuario.getId());
    assertFalse(usuario.getIsAdmin());
    assertTrue(usuarioRepository.existsByCorreo("laura@apexiron.com"));

    Categoria categoria = categoriaRepository.saveAndFlush(
        new Categoria("Suplementos", "Proteinas", "Proteinas de suero y veganas"));
    assertNotNull(categoria.getIdCategoria());

    Producto producto = productoRepository.saveAndFlush(new Producto(
        "Whey Protein", "Proteina aislada 2kg",
        new BigDecimal("1299.50"), 25, categoria));
    assertNotNull(producto.getIdProducto());
    assertEquals(categoria.getIdCategoria(), producto.getCategoria().getIdCategoria());

    Pedido pedido = pedidoRepository.saveAndFlush(
        new Pedido(LocalDate.of(2026, 11, 29), "PENDIENTE", usuario));
    assertNotNull(pedido.getIdPedido());

    DetallePedido detalle = new DetallePedido();
    detalle.setPedido(pedido);
    detalle.setProducto(producto);
    detalle.setCantidad(2);
    detalle.setPrecioUnitario(new BigDecimal("1299.50"));
    detalle.setSubtotal(new BigDecimal("2599.00"));
    DetallePedido guardado = detallePedidoRepository.saveAndFlush(detalle);
    assertNotNull(guardado.getIdDetalle());

    entityManager.clear();

    List<DetallePedido> porPedido = detallePedidoRepository.findByPedidoIdPedido(pedido.getIdPedido());
    assertEquals(1, porPedido.size());
    assertEquals(2, porPedido.get(0).getCantidad());
    assertEquals(0, new BigDecimal("2599.00").compareTo(porPedido.get(0).getSubtotal()));

    List<DetallePedido> porProducto = detallePedidoRepository.findByProductoId(producto.getIdProducto());
    assertEquals(1, porProducto.size());
    assertEquals(guardado.getIdDetalle(), porProducto.get(0).getIdDetalle());

    Categoria categoriaRecargada = categoriaRepository.findById(categoria.getIdCategoria()).orElseThrow();
    assertEquals(1, categoriaRecargada.getProductos().size());
    assertEquals("Whey Protein", categoriaRecargada.getProductos().get(0).getNombre());

    List<Producto> porCategoria = productoRepository.findByCategoria_IdCategoria(categoria.getIdCategoria());
    assertEquals(1, porCategoria.size());
    assertEquals("Whey Protein", porCategoria.get(0).getNombre());

    List<Producto> porNombre = productoRepository.findByNombreContainingIgnoreCase("whey");
    assertEquals(1, porNombre.size());
    assertEquals(producto.getIdProducto(), porNombre.get(0).getIdProducto());
  }

  @Test
  @DisplayName("Rechaza guardar un producto sin categoria asignada")
  void rechazaProductoSinCategoria() {
    Producto sinCategoria = new Producto(
        "Creatina", "Creatina monohidratada 300g",
        new BigDecimal("499.00"), 10, null);

    assertThrows(DataIntegrityViolationException.class,
        () -> productoRepository.saveAndFlush(sinCategoria));
  }
}
