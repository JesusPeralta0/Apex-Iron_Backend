package com.apexiron.ecommerce.dto;

// objeto de transferencia para recibir datos de una categoría
public class CategoriaRequestDTO {

    private String categoria;
    private String nombre;
    private String descripcion;

    public CategoriaRequestDTO() {
    }

    public CategoriaRequestDTO(String categoria, String nombre, String descripcion) {
        this.categoria = categoria;
        this.nombre = nombre;
        this.descripcion = descripcion;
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