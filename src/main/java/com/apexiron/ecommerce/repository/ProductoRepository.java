package com.apexiron.ecommerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.apexiron.ecommerce.model.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    @Override
    @EntityGraph(attributePaths = {"categoria"})
    List<Producto> findAll();

    @Override
    @EntityGraph(attributePaths = {"categoria"})
    Optional<Producto> findById(Integer id);

    @EntityGraph(attributePaths = {"categoria"})
    List<Producto> findByCategoria_IdCategoria(Integer idCategoria);

    @EntityGraph(attributePaths = {"categoria"})
    List<Producto> findByNombreContainingIgnoreCase(String nombre);

    @EntityGraph(attributePaths = {"categoria"})
    List<Producto> findByStockGreaterThan(Integer stock);

    @EntityGraph(attributePaths = {"categoria"})
    List<Producto> findByStockLessThanEqual(Integer stock);

    boolean existsByCategoria_IdCategoria(Integer idCategoria);
}
