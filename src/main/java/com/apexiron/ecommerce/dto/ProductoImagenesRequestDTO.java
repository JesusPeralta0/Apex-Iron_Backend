package com.apexiron.ecommerce.dto;

import java.util.List;

// solicitud para reemplazar las imagenes ordenadas de un producto existente
public class ProductoImagenesRequestDTO {

  private List<String> imagenes;

  public ProductoImagenesRequestDTO() {
  }

  public ProductoImagenesRequestDTO(List<String> imagenes) {
    this.imagenes = imagenes;
  }

  public List<String> getImagenes() {
    return imagenes;
  }

  public void setImagenes(List<String> imagenes) {
    this.imagenes = imagenes;
  }
}
