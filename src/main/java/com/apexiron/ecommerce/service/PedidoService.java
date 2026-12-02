package com.apexiron.ecommerce.service;

import java.time.LocalDate;
import java.util.List;

import com.apexiron.ecommerce.dto.CheckoutRequestDTO;
import com.apexiron.ecommerce.dto.CheckoutResponseDTO;
import com.apexiron.ecommerce.dto.PedidoRequestDTO;
import com.apexiron.ecommerce.dto.PedidoResponseDTO;

// interfaz de logica de negocio para pedidos
public interface PedidoService {

  List<PedidoResponseDTO> obtenerTodos();

  PedidoResponseDTO obtenerPorId(Integer idPedido);

  List<PedidoResponseDTO> obtenerPorUsuario(Integer usuarioId);

  List<PedidoResponseDTO> obtenerPorEstado(String estado);

  List<PedidoResponseDTO> obtenerPorFecha(LocalDate fechaPedido);

  PedidoResponseDTO crear(PedidoRequestDTO request);

  CheckoutResponseDTO realizarCheckout(CheckoutRequestDTO request);

  PedidoResponseDTO actualizar(Integer idPedido, PedidoRequestDTO request);

  PedidoResponseDTO actualizarEstado(Integer idPedido, String estado);

  void eliminar(Integer idPedido);
}
