package com.apexiron.ecommerce.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

public interface ImagenStorageService {

  List<String> guardarImagenesProducto(List<MultipartFile> archivos);

  void eliminarSiEsLocal(String url);
}
