package com.apexiron.ecommerce.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// entidad que representa la tabla pedido en la base de datos
@Entity
@Table(name = "pedido")
public class Pedido {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id_pedido")
  private Integer idPedido;

  @Column(name = "fecha_pedido", nullable = false)
  private LocalDate fechaPedido;

  @Column(name = "estado", length = 45, nullable = false)
  private String estado;

  // relacion muchos a uno con la tabla usuario
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "usuario_id_usuario", nullable = false)
  private Usuario usuario;

  public Pedido() {
  }

  public Pedido(LocalDate fechaPedido, String estado, Usuario usuario) {
    this.fechaPedido = fechaPedido;
    this.estado = estado;
    this.usuario = usuario;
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

  public Usuario getUsuario() {
    return usuario;
  }

  public void setUsuario(Usuario usuario) {
    this.usuario = usuario;
  }

  @Override
  public String toString() {
    Integer usuarioId = usuario != null ? usuario.getId() : null;
    return "Pedido [idPedido=" + idPedido
        + ", fechaPedido=" + fechaPedido
        + ", estado=" + estado
        + ", usuarioId=" + usuarioId + "]";
  }
}
