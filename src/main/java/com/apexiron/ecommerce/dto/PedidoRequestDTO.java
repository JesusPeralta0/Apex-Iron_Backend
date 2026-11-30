package com.apexiron.ecommerce.dto;

import java.time.LocalDate;

// objeto de transferencia para recibir datos de un pedido
public class PedidoRequestDTO {

  private LocalDate fechaPedido;
  private String estado;
  private Integer usuarioId;

  public PedidoRequestDTO() {
  }

  public PedidoRequestDTO(LocalDate fechaPedido, String estado, Integer usuarioId) {
    this.fechaPedido = fechaPedido;
    this.estado = estado;
    this.usuarioId = usuarioId;
  }

  public LocalDate getFechaPedido() {
    return fechaPedido;
  }

  public void setFechaPedido(LocalDate fechaPedido) {
    this.fechaPedido = fechaPedido;
  }

  public String getEstado() {
    return estado;
  }

  public void setEstado(String estado) {
    this.estado = estado;
  }

  public Integer getUsuarioId() {
    return usuarioId;
  }

  public void setUsuarioId(Integer usuarioId) {
    this.usuarioId = usuarioId;
  }
}
