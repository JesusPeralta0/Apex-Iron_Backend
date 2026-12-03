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

  @Column(name = "metodo_pago", length = 45, nullable = true)
  private String metodoPago;

  @Column(name = "nombre_envio", length = 100, nullable = true)
  private String nombreEnvio;

  @Column(name = "telefono_envio", length = 10, nullable = true)
  private String telefonoEnvio;

  @Column(name = "direccion_envio", length = 255, nullable = true)
  private String direccionEnvio;

  @Column(name = "referencia_pago", length = 45, nullable = true)
  private String referenciaPago;

  public Pedido() {
  }

  public Pedido(LocalDate fechaPedido, String estado, Usuario usuario) {
    this.fechaPedido = fechaPedido;
    this.estado = estado;
    this.usuario = usuario;
  }

  public Pedido(
      LocalDate fechaPedido,
      String estado,
      Usuario usuario,
      String metodoPago,
      String nombreEnvio,
      String telefonoEnvio,
      String direccionEnvio,
      String referenciaPago) {
    this.fechaPedido = fechaPedido;
    this.estado = estado;
    this.usuario = usuario;
    this.metodoPago = metodoPago;
    this.nombreEnvio = nombreEnvio;
    this.telefonoEnvio = telefonoEnvio;
    this.direccionEnvio = direccionEnvio;
    this.referenciaPago = referenciaPago;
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

  @Override
  public String toString() {
    Integer usuarioId = usuario != null ? usuario.getId() : null;
    return "Pedido [idPedido=" + idPedido
        + ", fechaPedido=" + fechaPedido
        + ", estado=" + estado
        + ", usuarioId=" + usuarioId + "]";
  }
}
