package com.apexiron.ecommerce.model;

import java.time.LocalDateTime;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// entidad para opiniones y calificaciones dejadas por clientes en el detalle de cada producto
@Entity
@Table(name = "resena")
public class Resena {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id_resena")
  private Integer idResena;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "id_producto", nullable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private Producto producto;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "usuario_id_usuario", nullable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private Usuario usuario;

  @Column(name = "calificacion", nullable = false)
  private Integer calificacion;

  @Column(name = "comentario", columnDefinition = "TEXT", nullable = false)
  private String comentario;

  @Column(name = "fecha_creacion", nullable = false)
  private LocalDateTime fechaCreacion;

  public Resena() {
  }

  public Resena(
      Producto producto,
      Usuario usuario,
      Integer calificacion,
      String comentario,
      LocalDateTime fechaCreacion) {
    this.producto = producto;
    this.usuario = usuario;
    this.calificacion = calificacion;
    this.comentario = comentario;
    this.fechaCreacion = fechaCreacion;
  }

  public Integer getIdResena() {
    return idResena;
  }

  public void setIdResena(Integer idResena) {
    this.idResena = idResena;
  }

  public Producto getProducto() {
    return producto;
  }

  public void setProducto(Producto producto) {
    this.producto = producto;
  }

  public Usuario getUsuario() {
    return usuario;
  }

  public void setUsuario(Usuario usuario) {
    this.usuario = usuario;
  }

  public Integer getCalificacion() {
    return calificacion;
  }

  public void setCalificacion(Integer calificacion) {
    this.calificacion = calificacion;
  }

  public String getComentario() {
    return comentario;
  }

  public void setComentario(String comentario) {
    this.comentario = comentario;
  }

  public LocalDateTime getFechaCreacion() {
    return fechaCreacion;
  }

  public void setFechaCreacion(LocalDateTime fechaCreacion) {
    this.fechaCreacion = fechaCreacion;
  }
}
