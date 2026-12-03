package com.apexiron.ecommerce.dto;

import java.time.LocalDate;

// objeto de transferencia para recibir datos de un pedido
public class PedidoRequestDTO {

  private LocalDate fechaPedido;
  private String estado;
  private Integer usuarioId;
  private String metodoPago;
  private String nombreEnvio;
  private String telefonoEnvio;
  private String direccionEnvio;
  private String referenciaPago;

  public PedidoRequestDTO() {
  }

  public PedidoRequestDTO(LocalDate fechaPedido, String estado, Integer usuarioId) {
    this.fechaPedido = fechaPedido;
    this.estado = estado;
    this.usuarioId = usuarioId;
  }

  public PedidoRequestDTO(
      LocalDate fechaPedido,
      String estado,
      Integer usuarioId,
      String metodoPago,
      String nombreEnvio,
      String telefonoEnvio,
      String direccionEnvio,
      String referenciaPago) {
    this.fechaPedido = fechaPedido;
    this.estado = estado;
    this.usuarioId = usuarioId;
    this.metodoPago = metodoPago;
    this.nombreEnvio = nombreEnvio;
    this.telefonoEnvio = telefonoEnvio;
    this.direccionEnvio = direccionEnvio;
    this.referenciaPago = referenciaPago;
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

  public String getMetodoPago() {
    return metodoPago;
  }

  public void setMetodoPago(String metodoPago) {
    this.metodoPago = metodoPago;
  }

  public String getNombreEnvio() {
    return nombreEnvio;
  }

  public void setNombreEnvio(String nombreEnvio) {
    this.nombreEnvio = nombreEnvio;
  }

  public String getTelefonoEnvio() {
    return telefonoEnvio;
  }

  public void setTelefonoEnvio(String telefonoEnvio) {
    this.telefonoEnvio = telefonoEnvio;
  }

  public String getDireccionEnvio() {
    return direccionEnvio;
  }

  public void setDireccionEnvio(String direccionEnvio) {
    this.direccionEnvio = direccionEnvio;
  }

  public String getReferenciaPago() {
    return referenciaPago;
  }

  public void setReferenciaPago(String referenciaPago) {
    this.referenciaPago = referenciaPago;
  }
}
