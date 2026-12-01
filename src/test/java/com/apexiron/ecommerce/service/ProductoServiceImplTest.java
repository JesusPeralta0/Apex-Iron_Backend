package com.apexiron.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.ProductoRequestDTO;
import com.apexiron.ecommerce.dto.ProductoResponseDTO;
import com.apexiron.ecommerce.model.Categoria;
import com.apexiron.ecommerce.model.DetallePedido;
import com.apexiron.ecommerce.model.Producto;
import com.apexiron.ecommerce.repository.CategoriaRepository;
import com.apexiron.ecommerce.repository.DetallePedidoRepository;
import com.apexiron.ecommerce.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class ProductoServiceImplTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private DetallePedidoRepository detallePedidoRepository;

    @InjectMocks
    private ProductoServiceImpl productoService;

    private Categoria crearCategoria(Integer id, String nombre) {
        Categoria categoria = new Categoria("Suplementos", nombre, "Descripcion de " + nombre);
        ReflectionTestUtils.setField(categoria, "idCategoria", id);
        return categoria;
    }

    private Producto crearProducto(Integer id, String nombre, BigDecimal precio, Integer stock, Categoria categoria) {
        Producto producto = new Producto(nombre, "Descripcion de " + nombre, precio, stock, categoria);
        ReflectionTestUtils.setField(producto, "id", id);
        return producto;
    }

    @Test
    @DisplayName("listarProductos sin filtros devuelve todos los productos mapeados")
    void listarProductosSinFiltros() {
        Categoria cat = crearCategoria(1, "Proteinas");
        Producto p1 = crearProducto(10, "Whey", new BigDecimal("1200.00"), 10, cat);
        Producto p2 = crearProducto(11, "Creatina", new BigDecimal("450.00"), 0, cat);
        when(productoRepository.findAll()).thenReturn(List.of(p1, p2));

        List<ProductoResponseDTO> resultado = productoService.listarProductos(null, null, null);

        assertEquals(2, resultado.size());
        assertEquals("Whey", resultado.get(0).getNombre());
        assertEquals(1, resultado.get(0).getCategoriaId());
        assertEquals("Proteinas", resultado.get(0).getCategoriaNombre());
    }

    @Test
    @DisplayName("listarProductos con disponibles=true devuelve solo productos con stock positivo")
    void listarProductosDisponiblesTrue() {
        Categoria cat = crearCategoria(1, "Proteinas");
        Producto p1 = crearProducto(10, "Whey", new BigDecimal("1200.00"), 5, cat);
        when(productoRepository.findByStockGreaterThan(0)).thenReturn(List.of(p1));

        List<ProductoResponseDTO> resultado = productoService.listarProductos(null, null, true);

        assertEquals(1, resultado.size());
        assertEquals(10, resultado.get(0).getIdProducto());
    }

    @Test
    @DisplayName("listarProductos con disponibles=false devuelve solo productos agotados")
    void listarProductosDisponiblesFalse() {
        Categoria cat = crearCategoria(1, "Proteinas");
        Producto agotado = crearProducto(11, "Creatina", new BigDecimal("450.00"), 0, cat);
        when(productoRepository.findByStockLessThanEqual(0)).thenReturn(List.of(agotado));

        List<ProductoResponseDTO> resultado = productoService.listarProductos(null, null, false);

        assertEquals(1, resultado.size());
        assertEquals("Creatina", resultado.get(0).getNombre());
        assertEquals(0, resultado.get(0).getStock());
    }

    @Test
    @DisplayName("listarProductos combina filtros de categoria, nombre y disponibles=false")
    void listarProductosCombinaFiltros() {
        Categoria cat = crearCategoria(1, "Proteinas");
        Producto disponible = crearProducto(10, "Whey Gold", new BigDecimal("1200.00"), 5, cat);
        Producto agotado = crearProducto(11, "Whey Isolate", new BigDecimal("1400.00"), 0, cat);
        Producto otro = crearProducto(12, "Creatina", new BigDecimal("450.00"), 0, cat);
        when(productoRepository.findByCategoria_IdCategoria(1)).thenReturn(List.of(disponible, agotado, otro));

        List<ProductoResponseDTO> resultado = productoService.listarProductos(1, "whey", false);

        assertEquals(1, resultado.size());
        assertEquals(11, resultado.get(0).getIdProducto());
    }

    @Test
    @DisplayName("obtenerPorId devuelve 404 si el producto no existe y 400 si el ID es invalido")
    void obtenerPorIdErrores() {
        ResponseStatusException badId = assertThrows(
                ResponseStatusException.class, () -> productoService.obtenerPorId(0));
        assertEquals(HttpStatus.BAD_REQUEST, badId.getStatusCode());

        when(productoRepository.findById(99)).thenReturn(Optional.empty());
        ResponseStatusException notFound = assertThrows(
                ResponseStatusException.class, () -> productoService.obtenerPorId(99));
        assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode());
    }

    @Test
    @DisplayName("listarPorCategoria devuelve 404 si la categoria no existe")
    void listarPorCategoriaInexistente() {
        when(categoriaRepository.existsById(99)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> productoService.listarPorCategoria(99));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    @DisplayName("crearProducto limpia textos, normaliza precio a 2 decimales y guarda")
    void crearProductoExitoso() {
        Categoria cat = crearCategoria(1, "Proteinas");
        ProductoRequestDTO request = new ProductoRequestDTO(
                "  Whey Protein  ", "  Proteina 2kg  ", new BigDecimal("1299.5"), 10, 1);

        when(categoriaRepository.findById(1)).thenReturn(Optional.of(cat));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> {
            Producto guardado = inv.getArgument(0);
            ReflectionTestUtils.setField(guardado, "id", 20);
            return guardado;
        });

        ProductoResponseDTO response = productoService.crearProducto(request);

        assertEquals(20, response.getIdProducto());
        assertEquals("Whey Protein", response.getNombre());
        assertEquals("Proteina 2kg", response.getDescripcion());
        assertEquals(new BigDecimal("1299.50"), response.getPrecio());
        assertEquals(10, response.getStock());
        assertEquals(1, response.getCategoriaId());
        assertEquals("Proteinas", response.getCategoriaNombre());
    }

    @Test
    @DisplayName("crearProducto rechaza nombre mayor a 45 caracteres con 400")
    void crearProductoRechazaNombreLargo() {
        String nombreLargo = "A".repeat(46);
        ProductoRequestDTO request = new ProductoRequestDTO(
                nombreLargo, "Descripcion valida", new BigDecimal("100.00"), 5, 1);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> productoService.crearProducto(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(productoRepository, never()).save(any());
    }

    @Test
    @DisplayName("crearProducto rechaza precio mayor al limite DECIMAL(10,2) con 400")
    void crearProductoRechazaPrecioExcesivo() {
        ProductoRequestDTO request = new ProductoRequestDTO(
                "Producto Caro", "Descripcion", new BigDecimal("100000000.00"), 5, 1);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> productoService.crearProducto(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(productoRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizarProducto actualiza los campos correctamente")
    void actualizarProductoExitoso() {
        Categoria catAnterior = crearCategoria(1, "Proteinas");
        Categoria catNueva = crearCategoria(2, "Pre-entreno");
        Producto existente = crearProducto(10, "Whey", new BigDecimal("1200.00"), 5, catAnterior);
        ProductoRequestDTO request = new ProductoRequestDTO(
                "Pre-Workout", "Energia intensa", new BigDecimal("699.99"), 15, 2);

        when(productoRepository.findById(10)).thenReturn(Optional.of(existente));
        when(categoriaRepository.findById(2)).thenReturn(Optional.of(catNueva));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponseDTO response = productoService.actualizarProducto(10, request);

        assertEquals(10, response.getIdProducto());
        assertEquals("Pre-Workout", response.getNombre());
        assertEquals(new BigDecimal("699.99"), response.getPrecio());
        assertEquals(15, response.getStock());
        assertEquals(2, response.getCategoriaId());
        assertEquals("Pre-entreno", response.getCategoriaNombre());
    }

    @Test
    @DisplayName("actualizarStock valida stock no negativo y actualiza inventario")
    void actualizarStock() {
        ResponseStatusException negativo = assertThrows(
                ResponseStatusException.class, () -> productoService.actualizarStock(10, -1));
        assertEquals(HttpStatus.BAD_REQUEST, negativo.getStatusCode());

        Categoria cat = crearCategoria(1, "Proteinas");
        Producto existente = crearProducto(10, "Whey", new BigDecimal("1200.00"), 5, cat);
        when(productoRepository.findById(10)).thenReturn(Optional.of(existente));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponseDTO response = productoService.actualizarStock(10, 30);

        assertEquals(30, response.getStock());
    }

    @Test
    @DisplayName("eliminarProducto devuelve 409 si tiene detalles de pedido asociados")
    void eliminarProductoConPedidosAsociadosDevuelve409() {
        when(productoRepository.existsById(10)).thenReturn(true);
        when(detallePedidoRepository.findByProductoId(10)).thenReturn(List.of(new DetallePedido()));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> productoService.eliminarProducto(10));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(productoRepository, never()).deleteById(10);
    }

    @Test
    @DisplayName("eliminarProducto elimina cuando existe y no tiene pedidos asociados")
    void eliminarProductoExitoso() {
        when(productoRepository.existsById(10)).thenReturn(true);
        when(detallePedidoRepository.findByProductoId(10)).thenReturn(List.of());

        productoService.eliminarProducto(10);

        verify(productoRepository).deleteById(10);
    }
}
