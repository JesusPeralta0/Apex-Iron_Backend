package com.apexiron.ecommerce.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad que representa a un usuario registrado en el sistema.
 *
 * Almacena la información personal y de acceso de un usuario,
 * así como su nivel de privilegios dentro de la aplicación.
 *
 * Esta entidad se encuentra asociada a la tabla {@code usuario}
 * de la base de datos.
 */
@Entity
@Table(name = "usuario")
public class Usuario {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id_usuario", nullable = false, unique = true)
  private Integer id;

  @Column(name = "nombre", nullable = false, length = 45)
  private String nombre;

  @Column(name = "apellido", nullable = false, length = 45)
  private String apellido;

  @Column(name = "correo", nullable = false, unique = true, length = 100)
  private String correo;

  @Column(name = "contraseña", nullable = false, length = 255)
  private String contrasena;

  @Column(name = "telefono", nullable = false, length = 10)
  private String telefono;

  @Column(name = "direccion", nullable = false, length = 255)
  private String direccion;

  @Column(name = "is_admin", nullable = false)
  private Boolean isAdmin = false;

  @Column(name = "email_verificado", nullable = false)
  private Boolean emailVerificado = true;

  /**
   * Constructor sin argumentos requerido por JPA
   * para la creación y gestión de entidades.
   */
  public Usuario() {
  }

  /**
   * Crea un nuevo usuario con la información proporcionada.
   *
   * @param nombre nombre del usuario
   * @param apellido apellido del usuario 
   * @param correo dirección de correo electrónico
   * @param contrasena contraseña del usuario
   * @param telefono número telefónico del usuario
   * @param direccion dirección del usuario
   */
  public Usuario(
      String nombre, String apellido, String correo, String contrasena,
      String telefono, String direccion) {
    this.nombre = nombre;
    this.apellido = apellido;
    this.correo = correo;
    this.contrasena = contrasena;
    this.telefono = telefono;
    this.direccion = direccion;
  }

  public Integer getId() {
    return id;
  }

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String nombre) {
    this.nombre = nombre;
  }

  public String getApellido() {
    return apellido;
  }

  public void setApellido(String apellido) {
    this.apellido = apellido;
  }

  public String getCorreo() {
    return correo;
  }

  public void setCorreo(String correo) {
    this.correo = correo;
  }

  public String getContrasena() {
    return contrasena;
  }

  public void setContrasena(String contrasena) {
    this.contrasena = contrasena;
  }

  public String getTelefono() {
    return telefono;
  }

  public void setTelefono(String telefono) {
    this.telefono = telefono;
  }

  public String getDireccion() {
    return direccion;
  }

  public void setDireccion(String direccion) {
    this.direccion = direccion;
  }

  public Boolean getIsAdmin() {
    return isAdmin;
  }

  public void setIsAdmin(Boolean isAdmin) {
    this.isAdmin = isAdmin;
  }

  public Boolean getEmailVerificado() {
    return emailVerificado;
  }

  public void setEmailVerificado(Boolean emailVerificado) {
    this.emailVerificado = emailVerificado != null ? emailVerificado : false;
  }

  @Override
  public String toString() {
    return "Usuario [getId()=" + getId()
        + ", getNombre()=" + getNombre()
        + ", getApellido()=" + getApellido()
        + ", getTelefono()=" + getTelefono()
        + ", getDireccion()=" + getDireccion()
        + ", getIsAdmin()=" + getIsAdmin() + "]";
  }
}
