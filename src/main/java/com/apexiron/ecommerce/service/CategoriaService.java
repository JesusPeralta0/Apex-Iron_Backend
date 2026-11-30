package com.apexiron.ecommerce.service;

import java.util.List;

import com.apexiron.ecommerce.dto.CategoriaRequestDTO;
import com.apexiron.ecommerce.dto.CategoriaResponseDTO;

// contrato del servicio de categorias
public interface CategoriaService {

    List<CategoriaResponseDTO> obtenerTodos();

    CategoriaResponseDTO obtenerPorId(Integer idCategoria);

    List<CategoriaResponseDTO> obtenerPorCategoria(String categoria);

    CategoriaResponseDTO crear(CategoriaRequestDTO request);

    CategoriaResponseDTO actualizar(Integer idCategoria, CategoriaRequestDTO request);

    void eliminar(Integer idCategoria);
}