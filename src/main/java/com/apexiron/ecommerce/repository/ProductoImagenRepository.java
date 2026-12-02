package com.apexiron.ecommerce.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.apexiron.ecommerce.model.ProductoImagen;

public interface ProductoImagenRepository extends JpaRepository<ProductoImagen, Integer> {

  List<ProductoImagen> findByProducto_IdOrderByOrdenAscIdImagenAsc(Integer productoId);

  boolean existsByUrl(String url);
}
