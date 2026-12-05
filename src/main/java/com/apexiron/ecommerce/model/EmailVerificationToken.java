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

// almacena codigos temporales cifrados para verificar correos de nuevos registros
@Entity
@Table(name = "email_verification_token")
public class EmailVerificationToken {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id_token")
  private Integer idToken;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "usuario_id_usuario", nullable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private Usuario usuario;

  @Column(name = "codigo_hash", length = 255, nullable = false)
  private String codigoHash;

  @Column(name = "fecha_expiracion", nullable = false)
  private LocalDateTime fechaExpiracion;

  @Column(name = "intentos", nullable = false)
  private Integer intentos = 0;

  @Column(name = "usado", nullable = false)
  private Boolean usado = false;

  @Column(name = "fecha_creacion", nullable = false)
  private LocalDateTime fechaCreacion;

  public EmailVerificationToken() {
  }

  public EmailVerificationToken(
      Usuario usuario,
      String codigoHash,
      LocalDateTime fechaExpiracion,
      LocalDateTime fechaCreacion) {
    this.usuario = usuario;
    this.codigoHash = codigoHash;
    this.fechaExpiracion = fechaExpiracion;
    this.fechaCreacion = fechaCreacion;
    this.intentos = 0;
    this.usado = false;
  }

  public Integer getIdToken() {
    return idToken;
  }

  public void setIdToken(Integer idToken) {
    this.idToken = idToken;
  }

  public Usuario getUsuario() {
    return usuario;
  }

  public void setUsuario(Usuario usuario) {
    this.usuario = usuario;
  }

  public String getCodigoHash() {
    return codigoHash;
  }

  public void setCodigoHash(String codigoHash) {
    this.codigoHash = codigoHash;
  }

  public LocalDateTime getFechaExpiracion() {
    return fechaExpiracion;
  }

  public void setFechaExpiracion(LocalDateTime fechaExpiracion) {
    this.fechaExpiracion = fechaExpiracion;
  }

  public Integer getIntentos() {
    return intentos;
  }

  public void setIntentos(Integer intentos) {
    this.intentos = intentos != null ? intentos : 0;
  }

  public Boolean getUsado() {
    return usado;
  }

  public void setUsado(Boolean usado) {
    this.usado = usado != null ? usado : false;
  }

  public LocalDateTime getFechaCreacion() {
    return fechaCreacion;
  }

  public void setFechaCreacion(LocalDateTime fechaCreacion) {
    this.fechaCreacion = fechaCreacion;
  }
}
