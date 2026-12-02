package com.apexiron.ecommerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.apexiron.ecommerce.model.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    @Override
    @EntityGraph(attributePaths = {"categoria", "imagenes"})
    List<Producto> findAll();

    @Override
    @EntityGraph(attributePaths = {"categoria", "imagenes"})
    Optional<Producto> findById(Integer id);

    @EntityGraph(attributePaths = {"categoria", "imagenes"})
    List<Producto> findByCategoria_IdCategoria(Integer idCategoria);

    @EntityGraph(attributePaths = {"categoria", "imagenes"})
    List<Producto> findByNombreContainingIgnoreCase(String nombre);

    @EntityGraph(attributePaths = {"categoria", "imagenes"})
    @Query("SELECT DISTINCT p FROM Producto p WHERE "
            + "LOWER(p.nombre) LIKE LOWER(CONCAT('%', :texto, '%')) "
            + "OR LOWER(p.marca) LIKE LOWER(CONCAT('%', :texto, '%')) "
            + "OR LOWER(p.modelo) LIKE LOWER(CONCAT('%', :texto, '%'))")
    List<Producto> buscarPorTexto(@Param("texto") String texto);

    @EntityGraph(attributePaths = {"categoria", "imagenes"})
    List<Producto> findByStockGreaterThan(Integer stock);

    @EntityGraph(attributePaths = {"categoria", "imagenes"})
    List<Producto> findByStockLessThanEqual(Integer stock);

    boolean existsByCategoria_IdCategoria(Integer idCategoria);
}
