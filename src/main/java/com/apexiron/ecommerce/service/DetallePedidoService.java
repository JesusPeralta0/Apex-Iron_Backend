package com.apexiron.ecommerce.service;

import java.util.List;

import com.apexiron.ecommerce.dto.DetallePedidoRequestDTO;
import com.apexiron.ecommerce.dto.DetallePedidoResponseDTO;

public interface DetallePedidoService {
    // agregue listar todos para cubrir la consulta general de detalles que faltaba en el contrato del modulo
    List<DetallePedidoResponseDTO> listarTodos();

    DetallePedidoResponseDTO buscarPorId(Integer id);

    List<DetallePedidoResponseDTO> listarPorPedido(Integer idPedido);

    List<DetallePedidoResponseDTO> listarPorProducto(Integer idProducto);

    // agregue crear para poder registrar productos dentro de un pedido calculando subtotal y descontando stock
    DetallePedidoResponseDTO crear(DetallePedidoRequestDTO request);

    // agregue actualizarcantidad para ajustar la cantidad de un detalle recalculando el subtotal y la diferencia de stock
    DetallePedidoResponseDTO actualizarCantidad(Integer idDetalle, Integer nuevaCantidad);

    // agregue eliminar para quitar un detalle del pedido y devolver el inventario al producto correspondiente
    void eliminar(Integer idDetalle);
}
