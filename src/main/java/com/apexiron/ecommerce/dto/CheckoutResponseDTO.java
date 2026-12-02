package com.apexiron.ecommerce.dto;

import java.util.List;

// respuesta del checkout atomico con el pedido creado (incluyendo total) y todos sus detalles
public class CheckoutResponseDTO {

  private PedidoResponseDTO pedido;
  private List<DetallePedidoResponseDTO> detalles;

  public CheckoutResponseDTO() {
  }

  public CheckoutResponseDTO(PedidoResponseDTO pedido, List<DetallePedidoResponseDTO> detalles) {
    this.pedido = pedido;
    this.detalles = detalles;
  }

  public PedidoResponseDTO getPedido() {
    return pedido;
  }

  public void setPedido(PedidoResponseDTO pedido) {
    this.pedido = pedido;
  }

  public List<DetallePedidoResponseDTO> getDetalles() {
    return detalles;
  }

  public void setDetalles(List<DetallePedidoResponseDTO> detalles) {
    this.detalles = detalles;
  }
}
