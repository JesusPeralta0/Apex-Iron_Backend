package com.apexiron.ecommerce.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "producto")
public class Producto {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id_producto")
  private Integer id;

  @Column(name = "nombre", length = 150, nullable = false)
  private String nombre;

  @Column(name = "descripcion", columnDefinition = "TEXT", nullable = false)
  private String descripcion;

  @Column(name = "caracteristicas_tecnicas", columnDefinition = "TEXT", nullable = true)
  private String caracteristicasTecnicas;

  @Column(name = "precio", precision = 10, scale = 2, nullable = false)
  private BigDecimal precio;

  @Column(name = "stock", nullable = false)
  private Integer stock;

  @Column(name = "marca", length = 60, nullable = false)
  private String marca;

  @Column(name = "modelo", length = 80, nullable = false)
  private String modelo;

  @Column(name = "calificacion", precision = 2, scale = 1, nullable = true)
  private BigDecimal calificacion;

  // relacion muchos a uno con la tabla categoria
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "categoria_id_categoria", nullable = false)
  private Categoria categoria;

  // relacion uno a muchos con la tabla normalizada producto_imagen
  @JsonIgnore
  @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("orden ASC, idImagen ASC")
  private List<ProductoImagen> imagenes = new ArrayList<>();

  // constructor vacio, lo exige JPA
  public Producto() {
  }

  public Producto(
      String nombre, String descripcion,
      BigDecimal precio, Integer stock, Categoria categoria) {
    this(nombre, descripcion, precio, stock, "Genérica", "Estándar", null, categoria);
  }

  public Producto(
      String nombre, String descripcion,
      BigDecimal precio, Integer stock,
      String marca, String modelo, BigDecimal calificacion,
      Categoria categoria) {
    this.nombre = nombre;
    this.descripcion = descripcion;
    this.precio = precio;
    this.stock = stock;
    this.marca = marca;
    this.modelo = modelo;
    this.calificacion = calificacion;
    this.categoria = categoria;
  }

  public Integer getIdProducto() {
    return id;
  }

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String nombre) {
    this.nombre = nombre;
  }

  public String getDescripcion() {
    return descripcion;
  }

  public void setDescripcion(String descripcion) {
    this.descripcion = descripcion;
  }

  public String getCaracteristicasTecnicas() {
    return caracteristicasTecnicas;
  }

  public void setCaracteristicasTecnicas(String caracteristicasTecnicas) {
    this.caracteristicasTecnicas = caracteristicasTecnicas;
  }

  public BigDecimal getPrecio() {
    return precio;
  }

  public void setPrecio(BigDecimal precio) {
    this.precio = precio;
  }

  public Integer getStock() {
    return stock;
  }

  public void setStock(Integer stock) {
    this.stock = stock;
  }

  public String getMarca() {
    return marca;
  }

  public void setMarca(String marca) {
    this.marca = marca;
  }

  public String getModelo() {
    return modelo;
  }

  public void setModelo(String modelo) {
    this.modelo = modelo;
  }

  public BigDecimal getCalificacion() {
    return calificacion;
  }

  public void setCalificacion(BigDecimal calificacion) {
    this.calificacion = calificacion;
  }

  public Categoria getCategoria() {
    return categoria;
  }

  public void setCategoria(Categoria categoria) {
    this.categoria = categoria;
  }

  public List<ProductoImagen> getImagenes() {
    return imagenes;
  }

  public void setImagenes(List<ProductoImagen> imagenes) {
    this.imagenes = imagenes != null ? imagenes : new ArrayList<>();
  }

  // reemplaza el listado ordenado de imagenes disparando orphanRemoval sobre las anteriores
  public void reemplazarImagenes(List<String> urls) {
    this.imagenes.clear();
    if (urls == null) {
      return;
    }
    for (int i = 0; i < urls.size(); i++) {
      this.imagenes.add(new ProductoImagen(this, urls.get(i), i));
    }
  }

  // devuelve las urls ordenadas de imagenes como lista inmutable (nunca null)
  public List<String> obtenerUrlsImagenes() {
    if (this.imagenes == null || this.imagenes.isEmpty()) {
      return List.of();
    }
    return this.imagenes.stream()
        .map(ProductoImagen::getUrl)
        .toList();
  }

  @Override
  public String toString() {
    return "Producto [getIdProducto()=" + getIdProducto()
        + ", getNombre()=" + getNombre()
        + ", getMarca()=" + getMarca()
        + ", getModelo()=" + getModelo()
        + ", getDescripcion()=" + getDescripcion()
        + ", getCaracteristicasTecnicas()=" + getCaracteristicasTecnicas()
        + ", getPrecio()=" + getPrecio()
        + ", getStock()=" + getStock()
        + ", getCalificacion()=" + getCalificacion()
        + "]";
  }
}
