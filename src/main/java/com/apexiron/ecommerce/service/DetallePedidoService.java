package com.apexiron.ecommerce.service;

import com.apexiron.ecommerce.dto.DetallePedidoResponseDTO;
import java.util.List;

public interface DetallePedidoService {
    DetallePedidoResponseDTO buscarPorId(Integer id);
    List<DetallePedidoResponseDTO> listarPorPedido(Integer idPedido);
    List<DetallePedidoResponseDTO> listarPorProducto(Integer idProducto);
}
