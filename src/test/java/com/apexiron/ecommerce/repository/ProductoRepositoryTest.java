package com.apexiron.ecommerce.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import com.apexiron.ecommerce.model.Categoria;
import com.apexiron.ecommerce.model.Producto;

@DataJpaTest
class ProductoRepositoryTest {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Categoria suplementos;
    private Categoria pesas;

    @BeforeEach
    void setUp() {
        suplementos = entityManager.persistAndFlush(
                new Categoria("Suplementos", "Proteinas", "Proteinas y aminoacidos"));
        pesas = entityManager.persistAndFlush(
                new Categoria("Equipamiento", "Pesas", "Discos y mancuernas"));
    }

    @Test
    @DisplayName("findByStockGreaterThan y findByStockLessThanEqual filtran disponibles y agotados")
    void filtraPorDisponibilidadDeStock() {
        productoRepository.save(new Producto(
                "Whey Protein", "Proteina 2kg", new BigDecimal("1200.00"), 10, suplementos));
        productoRepository.save(new Producto(
                "Creatina", "Creatina 300g", new BigDecimal("450.00"), 0, suplementos));
        productoRepository.save(new Producto(
                "Mancuerna 15kg", "Mancuerna hexagonal", new BigDecimal("700.00"), 5, pesas));
        productoRepository.flush();
        entityManager.clear();

        List<Producto> disponibles = productoRepository.findByStockGreaterThan(0);
        List<Producto> agotados = productoRepository.findByStockLessThanEqual(0);

        assertEquals(2, disponibles.size());
        assertTrue(disponibles.stream().allMatch(p -> p.getStock() > 0));
        assertEquals(1, agotados.size());
        assertEquals("Creatina", agotados.get(0).getNombre());
        assertEquals("Proteinas", agotados.get(0).getCategoria().getNombre());
    }

    @Test
    @DisplayName("existsByCategoria_IdCategoria identifica categorias con y sin productos")
    void existsByCategoriaVerificaProductosAsociados() {
        Categoria sinProductos = entityManager.persistAndFlush(
                new Categoria("Accesorios", "Guantes", "Guantes de entrenamiento"));
        productoRepository.saveAndFlush(new Producto(
                "Whey Protein", "Proteina 2kg", new BigDecimal("1200.00"), 10, suplementos));

        assertTrue(productoRepository.existsByCategoria_IdCategoria(suplementos.getIdCategoria()));
        assertFalse(productoRepository.existsByCategoria_IdCategoria(sinProductos.getIdCategoria()));
    }

    @Test
    @DisplayName("findByNombreContainingIgnoreCase busca sin distinguir mayusculas")
    void buscaPorNombreIgnorandoMayusculas() {
        productoRepository.saveAndFlush(new Producto(
                "Whey Protein Gold", "Proteina aislada", new BigDecimal("1499.00"), 12, suplementos));
        entityManager.clear();

        List<Producto> encontrados = productoRepository.findByNombreContainingIgnoreCase("protein");

        assertEquals(1, encontrados.size());
        assertEquals("Whey Protein Gold", encontrados.get(0).getNombre());
        assertEquals(suplementos.getIdCategoria(), encontrados.get(0).getCategoria().getIdCategoria());
    }

    @Test
    @DisplayName("buscarPorTexto encuentra coincidencias en nombre, marca y modelo")
    void buscarPorTextoEnNombreMarcaYModelo() {
        Producto ryzen = new Producto(
                "Procesador AMD Ryzen 5 7600",
                "6 nucleos Zen 4",
                new BigDecimal("3999.00"),
                18,
                "AMD",
                "100-100001015BOX",
                new BigDecimal("4.8"),
                suplementos);
        ryzen.reemplazarImagenes(List.of("/res/productos/ryzen-vf.png", "/res/productos/ryzen-vl.png"));
        productoRepository.saveAndFlush(ryzen);
        entityManager.clear();

        assertEquals(1, productoRepository.buscarPorTexto("ryzen").size());
        assertEquals(1, productoRepository.buscarPorTexto("amd").size());
        assertEquals(1, productoRepository.buscarPorTexto("1015box").size());

        Producto cargado = productoRepository.findById(ryzen.getIdProducto()).orElseThrow();
        assertEquals(
                List.of("/res/productos/ryzen-vf.png", "/res/productos/ryzen-vl.png"),
                cargado.obtenerUrlsImagenes());

        // reemplazarImagenes elimina huerfanos y mantiene el nuevo orden
        cargado.reemplazarImagenes(List.of("/uploads/productos/nueva1.png", "/uploads/productos/nueva2.png"));
        productoRepository.saveAndFlush(cargado);
        entityManager.clear();

        Producto actualizado = productoRepository.findById(ryzen.getIdProducto()).orElseThrow();
        assertEquals(
                List.of("/uploads/productos/nueva1.png", "/uploads/productos/nueva2.png"),
                actualizado.obtenerUrlsImagenes());
    }
}
