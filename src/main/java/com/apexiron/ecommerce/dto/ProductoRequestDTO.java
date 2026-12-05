package com.apexiron.ecommerce.dto;

import java.math.BigDecimal;
import java.util.List;

public class ProductoRequestDTO {

    private String nombre;
    private String descripcion;
    private String caracteristicasTecnicas;
    private BigDecimal precio;
    private Integer stock;
    private Integer categoriaId;
    private String marca;
    private String modelo;
    private BigDecimal calificacion;
    private List<String> imagenes;

    public ProductoRequestDTO() {
    }

    public ProductoRequestDTO(String nombre, String descripcion, BigDecimal precio, Integer stock, Integer categoriaId) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.stock = stock;
        this.categoriaId = categoriaId;
    }

    public ProductoRequestDTO(
            String nombre,
            String descripcion,
            BigDecimal precio,
            Integer stock,
            Integer categoriaId,
            String marca,
            String modelo,
            BigDecimal calificacion,
            List<String> imagenes) {
        this(nombre, descripcion, null, precio, stock, categoriaId, marca, modelo, calificacion, imagenes);
    }

    public ProductoRequestDTO(
            String nombre,
            String descripcion,
            String caracteristicasTecnicas,
            BigDecimal precio,
            Integer stock,
            Integer categoriaId,
            String marca,
            String modelo,
            BigDecimal calificacion,
            List<String> imagenes) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.caracteristicasTecnicas = caracteristicasTecnicas;
        this.precio = precio;
        this.stock = stock;
        this.categoriaId = categoriaId;
        this.marca = marca;
        this.modelo = modelo;
        this.calificacion = calificacion;
        this.imagenes = imagenes;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getCaracteristicasTecnicas() { return caracteristicasTecnicas; }
    public void setCaracteristicasTecnicas(String caracteristicasTecnicas) { this.caracteristicasTecnicas = caracteristicasTecnicas; }

    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }

    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }

    public Integer getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Integer categoriaId) { this.categoriaId = categoriaId; }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }

    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }

    public BigDecimal getCalificacion() { return calificacion; }
    public void setCalificacion(BigDecimal calificacion) { this.calificacion = calificacion; }

    public List<String> getImagenes() { return imagenes; }
    public void setImagenes(List<String> imagenes) { this.imagenes = imagenes; }
}
