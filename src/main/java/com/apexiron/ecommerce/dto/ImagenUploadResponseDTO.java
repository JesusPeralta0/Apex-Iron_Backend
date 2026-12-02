package com.apexiron.ecommerce.dto;

import java.util.List;

// respuesta del endpoint de subida de imagenes de productos
public class ImagenUploadResponseDTO {

  private List<String> urls;

  public ImagenUploadResponseDTO() {
  }

  public ImagenUploadResponseDTO(List<String> urls) {
    this.urls = urls;
  }

  public List<String> getUrls() {
    return urls;
  }

  public void setUrls(List<String> urls) {
    this.urls = urls;
  }
}
