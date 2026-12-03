package com.apexiron.ecommerce.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// entidad hija normalizada para almacenar las imagenes ordenadas de cada producto
@Entity
@Table(name = "producto_imagen")
public class ProductoImagen {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id_imagen")
  private Integer idImagen;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "id_producto", nullable = false)
  private Producto producto;

  @Column(name = "url", length = 500, nullable = false)
  private String url;

  @Column(name = "orden", nullable = false)
  private Integer orden = 0;

  public ProductoImagen() {
  }

  public ProductoImagen(Producto producto, String url, Integer orden) {
    this.producto = producto;
    this.url = url;
    this.orden = orden != null ? orden : 0;
  }

  public Integer getIdImagen() {
    return idImagen;
  }

  public void setIdImagen(Integer idImagen) {
    this.idImagen = idImagen;
  }

  public Producto getProducto() {
    return producto;
  }

  public void setProducto(Producto producto) {
    this.producto = producto;
  }

  public String getUrl() {
    return url;
  }

  public void setUrl(String url) {
    this.url = url;
  }

  public Integer getOrden() {
    return orden;
  }

  public void setOrden(Integer orden) {
    this.orden = orden != null ? orden : 0;
  }
}
