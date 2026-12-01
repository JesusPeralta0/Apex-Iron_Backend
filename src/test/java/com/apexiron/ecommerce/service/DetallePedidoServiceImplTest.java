package com.apexiron.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.DetallePedidoRequestDTO;
import com.apexiron.ecommerce.dto.DetallePedidoResponseDTO;
import com.apexiron.ecommerce.model.Categoria;
import com.apexiron.ecommerce.model.DetallePedido;
import com.apexiron.ecommerce.model.Pedido;
import com.apexiron.ecommerce.model.Producto;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.DetallePedidoRepository;
import com.apexiron.ecommerce.repository.PedidoRepository;
import com.apexiron.ecommerce.repository.ProductoRepository;

// agregue pruebas unitarias del servicio porque no habia cobertura para validaciones, calculo de subtotal ni control de stock
@ExtendWith(MockitoExtension.class)
class DetallePedidoServiceImplTest {

    @Mock
    private DetallePedidoRepository detallePedidoRepository;

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private DetallePedidoServiceImpl detallePedidoService;

    private Pedido pedidoUno;
    private Producto productoUno;

    @BeforeEach
    void setUp() {
        Usuario usuario = new Usuario(
                "Carlos", "Estrada", "carlos@apexiron.com", "secret", "5551112222", "Av. Central 10");
        pedidoUno = new Pedido(LocalDate.of(2026, 11, 30), "PENDIENTE", usuario);
        pedidoUno.setIdPedido(10);

        Categoria categoria = new Categoria("Suplementos", "Proteinas", "Suero de leche");
        productoUno = crearProductoConId(20, "Whey Protein", new BigDecimal("1200.00"), 10, categoria);
    }

    @Test
    @DisplayName("listarTodos devuelve la lista de detalles mapeados incluyendo nombreProducto")
    void listarTodosDevuelveLista() {
        DetallePedido detalle = crearDetalle(1, pedidoUno, productoUno, 2, new BigDecimal("1200.00"), new BigDecimal("2400.00"));
        when(detallePedidoRepository.findAll()).thenReturn(List.of(detalle));

        List<DetallePedidoResponseDTO> resultado = detallePedidoService.listarTodos();

        assertEquals(1, resultado.size());
        assertEquals(1, resultado.get(0).getIdDetalle());
        assertEquals(10, resultado.get(0).getIdPedido());
        assertEquals(20, resultado.get(0).getIdProducto());
        assertEquals("Whey Protein", resultado.get(0).getNombreProducto());
        assertEquals(0, new BigDecimal("2400.00").compareTo(resultado.get(0).getSubtotal()));
    }

    @Test
    @DisplayName("toDTO soporta relaciones nulas en pedido o producto sin lanzar NullPointerException")
    void toDtoSoportaRelacionesNulas() {
        DetallePedido sinRelaciones = crearDetalle(2, null, null, 1, new BigDecimal("100.00"), new BigDecimal("100.00"));
        when(detallePedidoRepository.findById(2)).thenReturn(Optional.of(sinRelaciones));

        DetallePedidoResponseDTO dto = detallePedidoService.buscarPorId(2);

        assertEquals(2, dto.getIdDetalle());
        assertNull(dto.getIdPedido());
        assertNull(dto.getIdProducto());
        assertNull(dto.getNombreProducto());
    }

    @Test
    @DisplayName("buscarPorId lanza 404 NOT_FOUND cuando el detalle no existe")
    void buscarPorIdInexistenteLanzaNotFound() {
        when(detallePedidoRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> detallePedidoService.buscarPorId(99));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    @DisplayName("buscarPorId, listarPorPedido y listarPorProducto rechazan ids nulos o menores a uno con 400")
    void consultasRechazanIdsInvalidos() {
        ResponseStatusException exIdNulo = assertThrows(
                ResponseStatusException.class, () -> detallePedidoService.buscarPorId(null));
        ResponseStatusException exIdCero = assertThrows(
                ResponseStatusException.class, () -> detallePedidoService.buscarPorId(0));
        ResponseStatusException exPedidoInvalido = assertThrows(
                ResponseStatusException.class, () -> detallePedidoService.listarPorPedido(-1));
        ResponseStatusException exProductoInvalido = assertThrows(
                ResponseStatusException.class, () -> detallePedidoService.listarPorProducto(null));

        assertEquals(HttpStatus.BAD_REQUEST, exIdNulo.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, exIdCero.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, exPedidoInvalido.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, exProductoInvalido.getStatusCode());
    }

    @Test
    @DisplayName("listarPorPedido y listarPorProducto devuelven los detalles filtrados")
    void listarPorPedidoYPorProductoFuncionan() {
        DetallePedido detalle = crearDetalle(3, pedidoUno, productoUno, 1, new BigDecimal("1200.00"), new BigDecimal("1200.00"));
        when(detallePedidoRepository.findByPedidoIdPedido(10)).thenReturn(List.of(detalle));
        when(detallePedidoRepository.findByProductoId(20)).thenReturn(List.of(detalle));

        assertEquals(1, detallePedidoService.listarPorPedido(10).size());
        assertEquals(1, detallePedidoService.listarPorProducto(20).size());
    }

    @Test
    @DisplayName("crear calcula precioUnitario y subtotal automaticamente y descuenta el stock del producto")
    void crearCalculaSubtotalYDescuentaStock() {
        DetallePedidoRequestDTO request = new DetallePedidoRequestDTO(10, 20, 3);
        when(pedidoRepository.findById(10)).thenReturn(Optional.of(pedidoUno));
        when(productoRepository.findById(20)).thenReturn(Optional.of(productoUno));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detallePedidoRepository.save(any(DetallePedido.class))).thenAnswer(inv -> {
            DetallePedido d = inv.getArgument(0);
            d.setIdDetalle(50);
            return d;
        });

        DetallePedidoResponseDTO creado = detallePedidoService.crear(request);

        assertEquals(50, creado.getIdDetalle());
        assertEquals(10, creado.getIdPedido());
        assertEquals(20, creado.getIdProducto());
        assertEquals("Whey Protein", creado.getNombreProducto());
        assertEquals(3, creado.getCantidad());
        assertEquals(0, new BigDecimal("1200.00").compareTo(creado.getPrecioUnitario()));
        assertEquals(0, new BigDecimal("3600.00").compareTo(creado.getSubtotal()));
        assertEquals(7, productoUno.getStock());
        verify(productoRepository).save(productoUno);
        verify(detallePedidoRepository).save(any(DetallePedido.class));
    }

    @Test
    @DisplayName("crear lanza 409 CONFLICT cuando el stock es insuficiente y no guarda cambios")
    void crearSinStockLanzaConflict() {
        DetallePedidoRequestDTO request = new DetallePedidoRequestDTO(10, 20, 15);
        when(pedidoRepository.findById(10)).thenReturn(Optional.of(pedidoUno));
        when(productoRepository.findById(20)).thenReturn(Optional.of(productoUno));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> detallePedidoService.crear(request));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals(10, productoUno.getStock());
        verify(productoRepository, never()).save(any());
        verify(detallePedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("crear lanza 404 NOT_FOUND cuando pedido o producto no existen")
    void crearConPedidoOProductoInexistenteLanzaNotFound() {
        when(pedidoRepository.findById(99)).thenReturn(Optional.empty());
        ResponseStatusException exPedido = assertThrows(
                ResponseStatusException.class,
                () -> detallePedidoService.crear(new DetallePedidoRequestDTO(99, 20, 1)));
        assertEquals(HttpStatus.NOT_FOUND, exPedido.getStatusCode());

        when(pedidoRepository.findById(10)).thenReturn(Optional.of(pedidoUno));
        when(productoRepository.findById(88)).thenReturn(Optional.empty());
        ResponseStatusException exProducto = assertThrows(
                ResponseStatusException.class,
                () -> detallePedidoService.crear(new DetallePedidoRequestDTO(10, 88, 1)));
        assertEquals(HttpStatus.NOT_FOUND, exProducto.getStatusCode());
    }

    @Test
    @DisplayName("crear lanza 400 BAD_REQUEST cuando la solicitud o cantidad son invalidas")
    void crearConDatosInvalidosLanzaBadRequest() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(
                ResponseStatusException.class, () -> detallePedidoService.crear(null)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(
                ResponseStatusException.class,
                () -> detallePedidoService.crear(new DetallePedidoRequestDTO(10, 20, 0))).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(
                ResponseStatusException.class,
                () -> detallePedidoService.crear(new DetallePedidoRequestDTO(null, 20, 2))).getStatusCode());
    }

    @Test
    @DisplayName("actualizarCantidad al aumentar descuenta solo la diferencia de stock y recalcula subtotal")
    void actualizarCantidadAumentandoDescuentaDiferencia() {
        DetallePedido existente = crearDetalle(60, pedidoUno, productoUno, 2, new BigDecimal("1200.00"), new BigDecimal("2400.00"));
        when(detallePedidoRepository.findById(60)).thenReturn(Optional.of(existente));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detallePedidoRepository.save(any(DetallePedido.class))).thenAnswer(inv -> inv.getArgument(0));

        DetallePedidoResponseDTO actualizado = detallePedidoService.actualizarCantidad(60, 5);

        assertEquals(5, actualizado.getCantidad());
        assertEquals(0, new BigDecimal("6000.00").compareTo(actualizado.getSubtotal()));
        assertEquals(7, productoUno.getStock());
        verify(productoRepository).save(productoUno);
    }

    @Test
    @DisplayName("actualizarCantidad al disminuir devuelve la diferencia al stock y recalcula subtotal")
    void actualizarCantidadDisminuyendoDevuelveStock() {
        DetallePedido existente = crearDetalle(61, pedidoUno, productoUno, 4, new BigDecimal("1200.00"), new BigDecimal("4800.00"));
        when(detallePedidoRepository.findById(61)).thenReturn(Optional.of(existente));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detallePedidoRepository.save(any(DetallePedido.class))).thenAnswer(inv -> inv.getArgument(0));

        DetallePedidoResponseDTO actualizado = detallePedidoService.actualizarCantidad(61, 1);

        assertEquals(1, actualizado.getCantidad());
        assertEquals(0, new BigDecimal("1200.00").compareTo(actualizado.getSubtotal()));
        assertEquals(13, productoUno.getStock());
        verify(productoRepository).save(productoUno);
    }

    @Test
    @DisplayName("actualizarCantidad lanza 409 CONFLICT si no alcanza el stock para cubrir el aumento")
    void actualizarCantidadSinStockLanzaConflict() {
        DetallePedido existente = crearDetalle(62, pedidoUno, productoUno, 2, new BigDecimal("1200.00"), new BigDecimal("2400.00"));
        when(detallePedidoRepository.findById(62)).thenReturn(Optional.of(existente));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> detallePedidoService.actualizarCantidad(62, 15));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals(10, productoUno.getStock());
        verify(detallePedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("eliminar restaura el stock del producto y borra el detalle")
    void eliminarRestauraStockYBorraDetalle() {
        DetallePedido existente = crearDetalle(70, pedidoUno, productoUno, 3, new BigDecimal("1200.00"), new BigDecimal("3600.00"));
        when(detallePedidoRepository.findById(70)).thenReturn(Optional.of(existente));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        detallePedidoService.eliminar(70);

        assertEquals(13, productoUno.getStock());
        verify(productoRepository).save(productoUno);
        verify(detallePedidoRepository).delete(existente);
    }

    @Test
    @DisplayName("eliminar lanza 404 NOT_FOUND si el detalle no existe")
    void eliminarInexistenteLanzaNotFound() {
        when(detallePedidoRepository.findById(777)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> detallePedidoService.eliminar(777));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(detallePedidoRepository, never()).delete(any());
    }

    private DetallePedido crearDetalle(
            Integer id, Pedido pedido, Producto producto, Integer cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
        DetallePedido d = new DetallePedido();
        d.setIdDetalle(id);
        d.setPedido(pedido);
        d.setProducto(producto);
        d.setCantidad(cantidad);
        d.setPrecioUnitario(precioUnitario);
        d.setSubtotal(subtotal);
        return d;
    }

    private Producto crearProductoConId(
            Integer id, String nombre, BigDecimal precio, Integer stock, Categoria categoria) {
        Producto producto = new Producto(nombre, "Descripcion " + nombre, precio, stock, categoria);
        try {
            Field field = Producto.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(producto, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        return producto;
    }
}
