package com.apexiron.ecommerce.repository;

import com.apexiron.ecommerce.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {
    List<Categoria> findByCategoria(String categoria);
}
