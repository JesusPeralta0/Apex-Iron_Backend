package com.apexiron.ecommerce.service;

import com.apexiron.ecommerce.dto.ProductoRequestDTO;
import com.apexiron.ecommerce.dto.ProductoResponseDTO;
import com.apexiron.ecommerce.model.Categoria;
import com.apexiron.ecommerce.model.Producto;
import com.apexiron.ecommerce.repository.CategoriaRepository;
import com.apexiron.ecommerce.repository.DetallePedidoRepository;
import com.apexiron.ecommerce.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductoServiceImpl implements ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final DetallePedidoRepository detallePedidoRepository;

    public ProductoServiceImpl(ProductoRepository productoRepository,
                               CategoriaRepository categoriaRepository,
                               DetallePedidoRepository detallePedidoRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.detallePedidoRepository = detallePedidoRepository;
    }

    @Override
    public List<ProductoResponseDTO> listarProductos(Integer categoriaId, String nombre, Boolean disponibles) {
        List<Producto> productos;

        if (categoriaId != null) {
            productos = productoRepository.findByCategoria_IdCategoria(categoriaId);
        } else if (nombre != null && !nombre.isBlank()) {
            productos = productoRepository.findByNombreContainingIgnoreCase(nombre.trim());
        } else if (Boolean.TRUE.equals(disponibles)) {
            productos = productoRepository.findByStockGreaterThan(0);
        } else {
            productos = productoRepository.findAll();
        }

        return productos.stream()
                .filter(p -> categoriaId == null || (p.getCategoria() != null && p.getCategoria().getIdCategoria().equals(categoriaId)))
                .filter(p -> nombre == null || nombre.isBlank() || p.getNombre().toLowerCase().contains(nombre.trim().toLowerCase()))
                .filter(p -> !Boolean.TRUE.equals(disponibles) || (p.getStock() != null && p.getStock() > 0))
                .map(this::mapearAResponse)
                .collect(Collectors.toList());
    }

    @Override
    public ProductoResponseDTO obtenerPorId(Integer idProducto) {
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto));
        return mapearAResponse(producto);
    }

    @Override
    public List<ProductoResponseDTO> listarPorCategoria(Integer categoriaId) {
        if (!categoriaRepository.existsById(categoriaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada con ID: " + categoriaId);
        }
        return productoRepository.findByCategoria_IdCategoria(categoriaId).stream()
                .map(this::mapearAResponse)
                .collect(Collectors.toList());
    }

    @Override
    public ProductoResponseDTO crearProducto(ProductoRequestDTO request) {
        validarDatosProducto(request);

        Categoria categoria = categoriaRepository.findById(request.getCategoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría especificada no existe"));

        Producto producto = new Producto();
        producto.setNombre(request.getNombre().trim());
        producto.setDescripcion(request.getDescripcion().trim());
        producto.setPrecio(request.getPrecio());
        producto.setStock(request.getStock());
        producto.setCategoria(categoria);

        return mapearAResponse(productoRepository.save(producto));
    }

    @Override
    public ProductoResponseDTO actualizarProducto(Integer idProducto, ProductoRequestDTO request) {
        validarDatosProducto(request);

        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto));

        Categoria categoria = categoriaRepository.findById(request.getCategoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría especificada no existe"));

        producto.setNombre(request.getNombre().trim());
        producto.setDescripcion(request.getDescripcion().trim());
        producto.setPrecio(request.getPrecio());
        producto.setStock(request.getStock());
        producto.setCategoria(categoria);

        return mapearAResponse(productoRepository.save(producto));
    }

    @Override
    public ProductoResponseDTO actualizarStock(Integer idProducto, Integer nuevoStock) {
        if (nuevoStock == null || nuevoStock < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El stock no puede ser negativo");
        }

        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto));

        producto.setStock(nuevoStock);
        return mapearAResponse(productoRepository.save(producto));
    }

    @Override
    public void eliminarProducto(Integer idProducto) {
        if (!productoRepository.existsById(idProducto)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto);
        }

        if (!detallePedidoRepository.findByProductoId(idProducto).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede eliminar el producto porque tiene pedidos asociados");
        }

        productoRepository.deleteById(idProducto);
    }

    private void validarDatosProducto(ProductoRequestDTO request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del producto son obligatorios");
        }
        if (request.getNombre() == null || request.getNombre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del producto es obligatorio");
        }
        if (request.getDescripcion() == null || request.getDescripcion().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La descripción del producto es obligatoria");
        }
        if (request.getCategoriaId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID de la categoría es obligatorio");
        }
        if (request.getPrecio() == null || request.getPrecio().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio debe ser mayor a 0");
        }
        if (request.getStock() == null || request.getStock() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El stock no puede ser negativo");
        }
    }

    private ProductoResponseDTO mapearAResponse(Producto p) {
        ProductoResponseDTO dto = new ProductoResponseDTO();
        dto.setIdProducto(p.getIdProducto());
        dto.setNombre(p.getNombre());
        dto.setDescripcion(p.getDescripcion());
        dto.setPrecio(p.getPrecio());
        dto.setStock(p.getStock());
        if (p.getCategoria() != null) {
            dto.setCategoriaId(p.getCategoria().getIdCategoria());
            dto.setCategoriaNombre(p.getCategoria().getNombre());
        }
        return dto;
    }
}
