package com.apexiron.ecommerce.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

class PedidoTest {

  @Test
  @DisplayName("Constructor vacio inicializa atributos en null")
  void constructorVacioInicializaNulos() {
    Pedido pedido = new Pedido();

    assertNull(pedido.getIdPedido());
    assertNull(pedido.getFechaPedido());
    assertNull(pedido.getEstado());
    assertNull(pedido.getUsuario());
  }

  @Test
  @DisplayName("Constructor con argumentos asigna fecha, estado y usuario")
  void constructorConArgumentosAsignaValores() {
    LocalDate fecha = LocalDate.of(2026, 11, 29);
    Usuario usuario = crearUsuarioConId(7);

    Pedido pedido = new Pedido(fecha, "PENDIENTE", usuario);

    assertNull(pedido.getIdPedido());
    assertEquals(fecha, pedido.getFechaPedido());
    assertEquals("PENDIENTE", pedido.getEstado());
    assertSame(usuario, pedido.getUsuario());
  }

  @Test
  @DisplayName("Getters y setters actualizan y retornan los campos correctamente")
  void gettersYSettersFuncionanCorrectamente() {
    Pedido pedido = new Pedido();
    LocalDate fecha = LocalDate.of(2026, 12, 1);
    Usuario usuario = crearUsuarioConId(15);

    pedido.setIdPedido(101);
    pedido.setFechaPedido(fecha);
    pedido.setEstado("ENVIADO");
    pedido.setUsuario(usuario);

    assertEquals(101, pedido.getIdPedido());
    assertEquals(fecha, pedido.getFechaPedido());
    assertEquals("ENVIADO", pedido.getEstado());
    assertSame(usuario, pedido.getUsuario());
  }

  @Test
  @DisplayName("toString incluye el id del usuario cuando esta presente")
  void toStringConUsuarioIncluyeUsuarioId() {
    LocalDate fecha = LocalDate.of(2026, 11, 29);
    Usuario usuario = crearUsuarioConId(42);
    Pedido pedido = new Pedido(fecha, "PAGADO", usuario);
    pedido.setIdPedido(10);

    String texto = pedido.toString();

    assertEquals(
        "Pedido [idPedido=10, fechaPedido=2026-11-29, estado=PAGADO, usuarioId=42]",
        texto);
  }

  @Test
  @DisplayName("toString muestra usuarioId=null cuando usuario es null")
  void toStringSinUsuarioMuestraNull() {
    LocalDate fecha = LocalDate.of(2026, 11, 29);
    Pedido pedido = new Pedido(fecha, "CANCELADO", null);
    pedido.setIdPedido(5);

    String texto = pedido.toString();

    assertEquals(
        "Pedido [idPedido=5, fechaPedido=2026-11-29, estado=CANCELADO, usuarioId=null]",
        texto);
  }

  @Test
  @DisplayName("Anotaciones JPA de Pedido coinciden con el esquema esperado")
  void anotacionesJpaSonCorrectas() throws NoSuchFieldException {
    assertNotNull(Pedido.class.getAnnotation(Entity.class));

    Table table = Pedido.class.getAnnotation(Table.class);
    assertNotNull(table);
    assertEquals("pedido", table.name());

    Field idField = Pedido.class.getDeclaredField("idPedido");
    assertNotNull(idField.getAnnotation(Id.class));
    GeneratedValue generatedValue = idField.getAnnotation(GeneratedValue.class);
    assertNotNull(generatedValue);
    assertEquals(GenerationType.IDENTITY, generatedValue.strategy());
    Column idCol = idField.getAnnotation(Column.class);
    assertEquals("id_pedido", idCol.name());

    Field fechaField = Pedido.class.getDeclaredField("fechaPedido");
    Column fechaCol = fechaField.getAnnotation(Column.class);
    assertEquals("fecha_pedido", fechaCol.name());
    assertFalse(fechaCol.nullable());

    Field estadoField = Pedido.class.getDeclaredField("estado");
    Column estadoCol = estadoField.getAnnotation(Column.class);
    assertEquals("estado", estadoCol.name());
    assertEquals(45, estadoCol.length());
    assertFalse(estadoCol.nullable());

    Field usuarioField = Pedido.class.getDeclaredField("usuario");
    ManyToOne manyToOne = usuarioField.getAnnotation(ManyToOne.class);
    assertNotNull(manyToOne);
    assertEquals(FetchType.LAZY, manyToOne.fetch());
    assertFalse(manyToOne.optional());
    JoinColumn joinColumn = usuarioField.getAnnotation(JoinColumn.class);
    assertNotNull(joinColumn);
    assertEquals("usuario_id_usuario", joinColumn.name());
    assertFalse(joinColumn.nullable());

    Column metodoPagoCol = Pedido.class.getDeclaredField("metodoPago").getAnnotation(Column.class);
    assertEquals("metodo_pago", metodoPagoCol.name());
    assertEquals(45, metodoPagoCol.length());

    Column nombreEnvioCol = Pedido.class.getDeclaredField("nombreEnvio").getAnnotation(Column.class);
    assertEquals("nombre_envio", nombreEnvioCol.name());
    assertEquals(100, nombreEnvioCol.length());

    Column telefonoEnvioCol = Pedido.class.getDeclaredField("telefonoEnvio").getAnnotation(Column.class);
    assertEquals("telefono_envio", telefonoEnvioCol.name());
    assertEquals(10, telefonoEnvioCol.length());

    Column direccionEnvioCol = Pedido.class.getDeclaredField("direccionEnvio").getAnnotation(Column.class);
    assertEquals("direccion_envio", direccionEnvioCol.name());
    assertEquals(255, direccionEnvioCol.length());

    Column referenciaPagoCol = Pedido.class.getDeclaredField("referenciaPago").getAnnotation(Column.class);
    assertEquals("referencia_pago", referenciaPagoCol.name());
    assertEquals(45, referenciaPagoCol.length());
  }

  private Usuario crearUsuarioConId(Integer id) {
    Usuario usuario = new Usuario(
        "Carlos", "Estrada", "carlos@example.com", "secret",
        "5551234567", "Calle 123");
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
