package com.apexiron.ecommerce.repository;


import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.apexiron.ecommerce.model.Producto;


public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    List<Producto> findByCategoria_IdCategoria(Integer idCategoria);

    List<Producto> findByNombreContainingIgnoreCase(String nombre);

    // Spring los genera a partir del nombre del método.
    // consultas auxiliares: Spring las genera a partir del nombre del método.

    List<Producto> findByStockGreaterThan(Integer stock);

    List<Producto> findByCategoria_IdCategoriaAndStockGreaterThan(Integer idCategoria, Integer stock);

    boolean existsByCategoria_IdCategoria(Integer idCategoria);
}