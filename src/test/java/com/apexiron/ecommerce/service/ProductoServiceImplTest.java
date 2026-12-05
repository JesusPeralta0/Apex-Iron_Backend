package com.apexiron.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.apexiron.ecommerce.repository.ProductoImagenRepository;
import com.apexiron.ecommerce.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class ProductoServiceImplTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private DetallePedidoRepository detallePedidoRepository;

    @Mock
    private ProductoImagenRepository productoImagenRepository;

    @Mock
    private ImagenStorageService imagenStorageService;

    @InjectMocks
    private ProductoServiceImpl productoService;

    private Categoria crearCategoria(Integer id, String nombre) {
        Categoria categoria = new Categoria("Componentes de alto rendimiento", nombre, "Descripcion de " + nombre);
        ReflectionTestUtils.setField(categoria, "idCategoria", id);
        return categoria;
    }

    private Producto crearProducto(
            Integer id,
            String nombre,
            BigDecimal precio,
            Integer stock,
            String marca,
            String modelo,
            BigDecimal calificacion,
            List<String> imagenes,
            Categoria categoria) {
        Producto producto = new Producto(
                nombre, "Descripcion de " + nombre, precio, stock, marca, modelo, calificacion, categoria);
        producto.reemplazarImagenes(imagenes);
        ReflectionTestUtils.setField(producto, "id", id);
        return producto;
    }

    private ProductoRequestDTO crearRequestValido(String nombre, Integer categoriaId) {
        return new ProductoRequestDTO(
                nombre,
                "Procesador Zen 4 de 6 nucleos",
                new BigDecimal("3999.5"),
                10,
                categoriaId,
                "AMD",
                "Ryzen 5 7600",
                new BigDecimal("4.8"),
                List.of("/res/productos/ryzen-vf.png", "/res/productos/ryzen-vl.png"));
    }

    @Test
    @DisplayName("listarProductos sin filtros devuelve todos los productos con categoriaGrupo, marca, modelo, calificacion e imagenes")
    void listarProductosSinFiltros() {
        Categoria cat = crearCategoria(1, "Procesadores");
        Producto p1 = crearProducto(
                10, "Ryzen 5 7600", new BigDecimal("3999.00"), 10,
                "AMD", "100-100001015BOX", new BigDecimal("4.8"),
                List.of("/res/productos/ryzen-vf.png"), cat);
        Producto p2 = crearProducto(
                11, "Core i5 14400F", new BigDecimal("3499.00"), 0,
                "Intel", "BX8071514400F", null,
                List.of("/res/productos/i5-vf.png"), cat);
        when(productoRepository.findAll()).thenReturn(List.of(p1, p2));

        List<ProductoResponseDTO> resultado = productoService.listarProductos(null, null, null);

        assertEquals(2, resultado.size());
        assertEquals("Ryzen 5 7600", resultado.get(0).getNombre());
        assertEquals(1, resultado.get(0).getCategoriaId());
        assertEquals("Procesadores", resultado.get(0).getCategoriaNombre());
        assertEquals("Componentes de alto rendimiento", resultado.get(0).getCategoriaGrupo());
        assertEquals("AMD", resultado.get(0).getMarca());
        assertEquals("100-100001015BOX", resultado.get(0).getModelo());
        assertEquals(new BigDecimal("4.8"), resultado.get(0).getCalificacion());
        assertEquals(List.of("/res/productos/ryzen-vf.png"), resultado.get(0).getImagenes());
        assertNull(resultado.get(1).getCalificacion());
    }

    @Test
    @DisplayName("listarProductos busca por nombre, marca y modelo sin distinguir mayusculas")
    void listarProductosBuscaPorNombreMarcaYModelo() {
        Categoria cat = crearCategoria(1, "Procesadores");
        Producto ryzen = crearProducto(
                10, "Procesador 6 Nucleos", new BigDecimal("3999.00"), 5,
                "AMD", "100-100001015BOX", new BigDecimal("4.8"),
                List.of("/res/productos/ryzen-vf.png"), cat);
        when(productoRepository.buscarPorTexto("amd")).thenReturn(List.of(ryzen));
        when(productoRepository.buscarPorTexto("1015box")).thenReturn(List.of(ryzen));

        List<ProductoResponseDTO> porMarca = productoService.listarProductos(null, "amd", null);
        List<ProductoResponseDTO> porModelo = productoService.listarProductos(null, "1015box", null);

        assertEquals(1, porMarca.size());
        assertEquals(10, porMarca.get(0).getIdProducto());
        assertEquals(1, porModelo.size());
        assertEquals(10, porModelo.get(0).getIdProducto());
    }

    @Test
    @DisplayName("listarProductos con disponibles=true y false filtra por stock")
    void listarProductosDisponibles() {
        Categoria cat = crearCategoria(1, "Procesadores");
        Producto p1 = crearProducto(
                10, "Ryzen 5", new BigDecimal("3999.00"), 5,
                "AMD", "7600", new BigDecimal("4.8"), List.of("/res/a.png"), cat);
        Producto p2 = crearProducto(
                11, "Core i5", new BigDecimal("3499.00"), 0,
                "Intel", "14400F", null, List.of("/res/b.png"), cat);

        when(productoRepository.findByStockGreaterThan(0)).thenReturn(List.of(p1));
        when(productoRepository.findByStockLessThanEqual(0)).thenReturn(List.of(p2));

        assertEquals(1, productoService.listarProductos(null, null, true).size());
        assertEquals(0, productoService.listarProductos(null, null, false).get(0).getStock());
    }

    @Test
    @DisplayName("listarProductos combina filtros de categoria, marca/texto y disponibles=false")
    void listarProductosCombinaFiltros() {
        Categoria cat = crearCategoria(1, "Procesadores");
        Producto disponible = crearProducto(
                10, "Ryzen 5 7600", new BigDecimal("3999.00"), 5,
                "AMD", "7600", new BigDecimal("4.8"), List.of("/res/a.png"), cat);
        Producto agotado = crearProducto(
                11, "Ryzen 7 7800X3D", new BigDecimal("6999.00"), 0,
                "AMD", "7800X3D", new BigDecimal("4.9"), List.of("/res/b.png"), cat);
        Producto otro = crearProducto(
                12, "Core i5", new BigDecimal("3499.00"), 0,
                "Intel", "14400F", null, List.of("/res/c.png"), cat);
        when(productoRepository.findByCategoria_IdCategoria(1)).thenReturn(List.of(disponible, agotado, otro));

        List<ProductoResponseDTO> resultado = productoService.listarProductos(1, "amd", false);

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
    @DisplayName("crearProducto limpia textos, normaliza precio y calificacion, y guarda imagenes ordenadas")
    void crearProductoExitoso() {
        Categoria cat = crearCategoria(1, "Procesadores");
        ProductoRequestDTO request = new ProductoRequestDTO(
                "  Tarjeta de video ASUS Dual GeForce RTX 4060 8GB  ",
                "  GPU 8GB GDDR6  ",
                "  Interfaz: PCIe 4.0 x8 | PSU recomendada: 550W | Solo PC de escritorio  ",
                new BigDecimal("6499.5"),
                10,
                1,
                "  ASUS  ",
                "  DUAL-RTX4060-O8G  ",
                new BigDecimal("4.86"),
                List.of("  /res/productos/rtx-vf.png  ", "https://cdn.apexiron.mx/rtx-vl.png"));

        when(categoriaRepository.findById(1)).thenReturn(Optional.of(cat));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> {
            Producto guardado = inv.getArgument(0);
            ReflectionTestUtils.setField(guardado, "id", 20);
            return guardado;
        });

        ProductoResponseDTO response = productoService.crearProducto(request);

        assertEquals(20, response.getIdProducto());
        assertEquals("Tarjeta de video ASUS Dual GeForce RTX 4060 8GB", response.getNombre());
        assertEquals("GPU 8GB GDDR6", response.getDescripcion());
        assertEquals("Interfaz: PCIe 4.0 x8 | PSU recomendada: 550W | Solo PC de escritorio",
                response.getCaracteristicasTecnicas());
        assertEquals(new BigDecimal("6499.50"), response.getPrecio());
        assertEquals(10, response.getStock());
        assertEquals(1, response.getCategoriaId());
        assertEquals("Procesadores", response.getCategoriaNombre());
        assertEquals("Componentes de alto rendimiento", response.getCategoriaGrupo());
        assertEquals("ASUS", response.getMarca());
        assertEquals("DUAL-RTX4060-O8G", response.getModelo());
        assertEquals(new BigDecimal("4.9"), response.getCalificacion());
        assertEquals(
                List.of("/res/productos/rtx-vf.png", "https://cdn.apexiron.mx/rtx-vl.png"),
                response.getImagenes());
    }

    @Test
    @DisplayName("crearProducto permite calificacion nula para productos nuevos")
    void crearProductoConCalificacionNula() {
        Categoria cat = crearCategoria(1, "Procesadores");
        ProductoRequestDTO request = crearRequestValido("Ryzen 5 7600", 1);
        request.setCalificacion(null);
        request.setCaracteristicasTecnicas("   ");

        when(categoriaRepository.findById(1)).thenReturn(Optional.of(cat));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponseDTO response = productoService.crearProducto(request);
        assertNull(response.getCalificacion());
        assertNull(response.getCaracteristicasTecnicas());
    }

    @Test
    @DisplayName("crearProducto rechaza nombre menor a 3 o mayor a 150 caracteres, calificacion fuera de rango e imagenes invalidas o Base64")
    void crearProductoValidacionesNuevas() {
        ProductoRequestDTO nombreCorto = crearRequestValido("AB", 1);
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> productoService.crearProducto(nombreCorto)).getStatusCode());

        ProductoRequestDTO nombreLargo = crearRequestValido("A".repeat(151), 1);
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> productoService.crearProducto(nombreLargo)).getStatusCode());

        ProductoRequestDTO sinMarca = crearRequestValido("Ryzen 5 7600", 1);
        sinMarca.setMarca("   ");
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> productoService.crearProducto(sinMarca)).getStatusCode());

        ProductoRequestDTO califBaja = crearRequestValido("Ryzen 5 7600", 1);
        califBaja.setCalificacion(new BigDecimal("0.9"));
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> productoService.crearProducto(califBaja)).getStatusCode());

        ProductoRequestDTO califAlta = crearRequestValido("Ryzen 5 7600", 1);
        califAlta.setCalificacion(new BigDecimal("5.1"));
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> productoService.crearProducto(califAlta)).getStatusCode());

        ProductoRequestDTO sinImagenes = crearRequestValido("Ryzen 5 7600", 1);
        sinImagenes.setImagenes(List.of());
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> productoService.crearProducto(sinImagenes)).getStatusCode());

        ProductoRequestDTO base64 = crearRequestValido("Ryzen 5 7600", 1);
        base64.setImagenes(List.of("data:image/png;base64,iVBORw0KGgo="));
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> productoService.crearProducto(base64)).getStatusCode());

        verify(productoRepository, never()).save(any());
    }

    @Test
    @DisplayName("crearProducto rechaza precio mayor al limite DECIMAL(10,2) con 400")
    void crearProductoRechazaPrecioExcesivo() {
        ProductoRequestDTO request = crearRequestValido("Producto Caro", 1);
        request.setPrecio(new BigDecimal("100000000.00"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> productoService.crearProducto(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(productoRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizarProducto actualiza atributos, reemplaza imagenes y limpia archivo local no referenciado")
    void actualizarProductoExitoso() {
        Categoria catAnterior = crearCategoria(1, "Procesadores");
        Categoria catNueva = crearCategoria(2, "Tarjetas de Video");
        Producto existente = crearProducto(
                10, "Ryzen 5", new BigDecimal("3999.00"), 5,
                "AMD", "7600", new BigDecimal("4.5"),
                List.of("/uploads/productos/vieja.png", "/uploads/productos/conservada.png"), catAnterior);
        ProductoRequestDTO request = new ProductoRequestDTO(
                "RTX 4060 Dual", "GPU 8GB", "  PCIe 4.0 x8 | 8GB GDDR6 | 550W  ",
                new BigDecimal("6999.99"), 15, 2,
                "ASUS", "DUAL-RTX4060", new BigDecimal("4.9"),
                List.of("/uploads/productos/conservada.png", "/uploads/productos/nueva.png"));

        when(productoRepository.findById(10)).thenReturn(Optional.of(existente));
        when(categoriaRepository.findById(2)).thenReturn(Optional.of(catNueva));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(productoImagenRepository.existsByUrl("/uploads/productos/vieja.png")).thenReturn(false);

        ProductoResponseDTO response = productoService.actualizarProducto(10, request);

        assertEquals(10, response.getIdProducto());
        assertEquals("RTX 4060 Dual", response.getNombre());
        assertEquals("PCIe 4.0 x8 | 8GB GDDR6 | 550W", response.getCaracteristicasTecnicas());
        assertEquals("ASUS", response.getMarca());
        assertEquals("DUAL-RTX4060", response.getModelo());
        assertEquals(new BigDecimal("4.9"), response.getCalificacion());
        assertEquals(
                List.of("/uploads/productos/conservada.png", "/uploads/productos/nueva.png"),
                response.getImagenes());
        verify(imagenStorageService).eliminarSiEsLocal("/uploads/productos/vieja.png");
        verify(imagenStorageService, never()).eliminarSiEsLocal("/uploads/productos/conservada.png");
    }

    @Test
    @DisplayName("actualizarImagenes reemplaza solo las imagenes del producto y borra archivos locales huerfanos")
    void actualizarImagenesExitoso() {
        Categoria cat = crearCategoria(1, "Procesadores");
        Producto existente = crearProducto(
                10, "Ryzen 5", new BigDecimal("3999.00"), 5,
                "AMD", "7600", new BigDecimal("4.5"),
                List.of("/uploads/productos/old1.png", "/res/productos/static.png"), cat);

        when(productoRepository.findById(10)).thenReturn(Optional.of(existente));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(productoImagenRepository.existsByUrl("/uploads/productos/old1.png")).thenReturn(false);

        ProductoResponseDTO response = productoService.actualizarImagenes(
                10, List.of("/uploads/productos/new1.png", "/uploads/productos/new2.png"));

        assertEquals(
                List.of("/uploads/productos/new1.png", "/uploads/productos/new2.png"),
                response.getImagenes());
        verify(imagenStorageService).eliminarSiEsLocal("/uploads/productos/old1.png");
        verify(imagenStorageService, never()).eliminarSiEsLocal("/res/productos/static.png");
    }

    @Test
    @DisplayName("actualizarStock valida stock no negativo y actualiza inventario")
    void actualizarStock() {
        ResponseStatusException negativo = assertThrows(
                ResponseStatusException.class, () -> productoService.actualizarStock(10, -1));
        assertEquals(HttpStatus.BAD_REQUEST, negativo.getStatusCode());

        Categoria cat = crearCategoria(1, "Procesadores");
        Producto existente = crearProducto(
                10, "Ryzen 5", new BigDecimal("3999.00"), 5,
                "AMD", "7600", new BigDecimal("4.8"), List.of("/res/a.png"), cat);
        when(productoRepository.findById(10)).thenReturn(Optional.of(existente));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponseDTO response = productoService.actualizarStock(10, 30);

        assertEquals(30, response.getStock());
    }

    @Test
    @DisplayName("eliminarProducto devuelve 409 si tiene detalles de pedido asociados")
    void eliminarProductoConPedidosAsociadosDevuelve409() {
        Categoria cat = crearCategoria(1, "Procesadores");
        Producto existente = crearProducto(
                10, "Ryzen 5", new BigDecimal("3999.00"), 5,
                "AMD", "7600", new BigDecimal("4.8"), List.of("/uploads/productos/a.png"), cat);
        when(productoRepository.findById(10)).thenReturn(Optional.of(existente));
        when(detallePedidoRepository.findByProductoId(10)).thenReturn(List.of(new DetallePedido()));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> productoService.eliminarProducto(10));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(productoRepository, never()).delete(any());
        verify(imagenStorageService, never()).eliminarSiEsLocal(any());
    }

    @Test
    @DisplayName("eliminarProducto elimina producto y limpia sus imagenes locales huerfanas")
    void eliminarProductoExitoso() {
        Categoria cat = crearCategoria(1, "Procesadores");
        Producto existente = crearProducto(
                10, "Ryzen 5", new BigDecimal("3999.00"), 5,
                "AMD", "7600", new BigDecimal("4.8"),
                List.of("/uploads/productos/local.png", "/res/productos/estatica.png"), cat);
        when(productoRepository.findById(10)).thenReturn(Optional.of(existente));
        when(detallePedidoRepository.findByProductoId(10)).thenReturn(List.of());
        when(productoImagenRepository.existsByUrl("/uploads/productos/local.png")).thenReturn(false);

        productoService.eliminarProducto(10);

        verify(productoRepository).delete(existente);
        verify(imagenStorageService).eliminarSiEsLocal("/uploads/productos/local.png");
        verify(imagenStorageService, never()).eliminarSiEsLocal("/res/productos/estatica.png");
    }
}
