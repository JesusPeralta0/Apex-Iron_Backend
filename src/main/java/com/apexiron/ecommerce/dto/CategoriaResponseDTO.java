package com.apexiron.ecommerce.dto;

// objeto de transferencia para devolver datos de una categoría
public class CategoriaResponseDTO {

    private Integer idCategoria;
    private String categoria;
    private String nombre;
    private String descripcion;

    public CategoriaResponseDTO() {
    }

    public CategoriaResponseDTO(Integer idCategoria, String categoria, String nombre, String descripcion) {
        this.idCategoria = idCategoria;
        this.categoria = categoria;
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public Integer getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(Integer idCategoria) {
        this.idCategoria = idCategoria;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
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
}