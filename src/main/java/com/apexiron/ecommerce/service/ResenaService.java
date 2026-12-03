package com.apexiron.ecommerce.service;

import java.util.List;

import com.apexiron.ecommerce.dto.ResenaRequestDTO;
import com.apexiron.ecommerce.dto.ResenaResponseDTO;

public interface ResenaService {

  List<ResenaResponseDTO> listarPorProducto(Integer idProducto);

  ResenaResponseDTO crearResena(Integer idProducto, ResenaRequestDTO request);

  void eliminarResena(Integer idProducto, Integer idResena);
}
