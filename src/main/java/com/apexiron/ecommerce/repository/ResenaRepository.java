package com.apexiron.ecommerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.apexiron.ecommerce.model.Resena;

public interface ResenaRepository extends JpaRepository<Resena, Integer> {

  @EntityGraph(attributePaths = {"usuario", "producto"})
  List<Resena> findByProducto_IdOrderByFechaCreacionDescIdResenaDesc(Integer productoId);

  @EntityGraph(attributePaths = {"usuario", "producto"})
  Optional<Resena> findByIdResenaAndProducto_Id(Integer idResena, Integer productoId);

  @Query("SELECT AVG(r.calificacion) FROM Resena r WHERE r.producto.id = :productoId")
  Double calcularPromedioPorProducto(@Param("productoId") Integer productoId);
}
