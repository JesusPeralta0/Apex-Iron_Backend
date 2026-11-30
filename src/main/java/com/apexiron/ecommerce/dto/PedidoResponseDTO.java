package com.apexiron.ecommerce.dto;

import java.time.LocalDate;

// objeto de transferencia para devolver datos de un pedido
public class PedidoResponseDTO {

  private Integer idPedido;
  private LocalDate fechaPedido;
  private String estado;
  private Long usuarioId;

  public PedidoResponseDTO() {
  }

  public PedidoResponseDTO(Integer idPedido, LocalDate fechaPedido, String estado, Long usuarioId) {
    this.idPedido = idPedido;
    this.fechaPedido = fechaPedido;
    this.estado = estado;
    this.usuarioId = usuarioId;
  }

  public Integer getIdPedido() {
    return idPedido;
  }

  public void setIdPedido(Integer idPedido) {
    this.idPedido = idPedido;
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

  public Long getUsuarioId() {
    return usuarioId;
  }

  public void setUsuarioId(Long usuarioId) {
    this.usuarioId = usuarioId;
  }
}
