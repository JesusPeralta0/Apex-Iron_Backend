package com.apexiron.ecommerce.service;

import java.util.List;

import com.apexiron.ecommerce.dto.PedidoRequestDTO;
import com.apexiron.ecommerce.dto.PedidoResponseDTO;

// interfaz de logica de negocio para pedidos
public interface PedidoService {

  List<PedidoResponseDTO> obtenerTodos();

  PedidoResponseDTO obtenerPorId(Integer idPedido);

  List<PedidoResponseDTO> obtenerPorUsuario(Integer usuarioId);

  List<PedidoResponseDTO> obtenerPorEstado(String estado);

  PedidoResponseDTO crear(PedidoRequestDTO request);

  PedidoResponseDTO actualizar(Integer idPedido, PedidoRequestDTO request);

  PedidoResponseDTO actualizarEstado(Integer idPedido, String estado);

  void eliminar(Integer idPedido);
}
