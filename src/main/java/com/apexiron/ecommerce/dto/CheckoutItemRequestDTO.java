package com.apexiron.ecommerce.dto;

// representa un producto y su cantidad dentro de una solicitud de checkout atomico
public class CheckoutItemRequestDTO {

  private Integer idProducto;
  private Integer cantidad;

  public CheckoutItemRequestDTO() {
  }

  public CheckoutItemRequestDTO(Integer idProducto, Integer cantidad) {
    this.idProducto = idProducto;
    this.cantidad = cantidad;
  }

  public Integer getIdProducto() {
    return idProducto;
  }

  public void setIdProducto(Integer idProducto) {
    this.idProducto = idProducto;
  }

  public Integer getCantidad() {
    return cantidad;
  }

  public void setCantidad(Integer cantidad) {
    this.cantidad = cantidad;
  }
}
