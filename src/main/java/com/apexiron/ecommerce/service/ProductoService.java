package com.apexiron.ecommerce.service;

import com.apexiron.ecommerce.dto.ProductoRequestDTO;
import com.apexiron.ecommerce.dto.ProductoResponseDTO;
import java.util.List;

public interface ProductoService {
    List<ProductoResponseDTO> listarProductos(Integer categoriaId, String nombre, Boolean disponibles);
    ProductoResponseDTO obtenerPorId(Integer idProducto);
    List<ProductoResponseDTO> listarPorCategoria(Integer categoriaId);
    ProductoResponseDTO crearProducto(ProductoRequestDTO request);
    ProductoResponseDTO actualizarProducto(Integer idProducto, ProductoRequestDTO request);
    ProductoResponseDTO actualizarStock(Integer idProducto, Integer nuevoStock);
    ProductoResponseDTO actualizarImagenes(Integer idProducto, List<String> imagenes);
    void eliminarProducto(Integer idProducto);
}
