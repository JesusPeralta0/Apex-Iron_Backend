package com.apexiron.ecommerce.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.ProductoRequestDTO;
import com.apexiron.ecommerce.dto.ProductoResponseDTO;
import com.apexiron.ecommerce.model.Categoria;
import com.apexiron.ecommerce.model.Producto;
import com.apexiron.ecommerce.repository.CategoriaRepository;
import com.apexiron.ecommerce.repository.DetallePedidoRepository;
import com.apexiron.ecommerce.repository.ProductoRepository;

@Service
@Transactional
public class ProductoServiceImpl implements ProductoService {

    private static final int MAX_NOMBRE_LENGTH = 45;
    private static final BigDecimal MAX_PRECIO = new BigDecimal("99999999.99");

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
    @Transactional(readOnly = true)
    public List<ProductoResponseDTO> listarProductos(Integer categoriaId, String nombre, Boolean disponibles) {
        if (categoriaId != null) {
            validarId(categoriaId, "El ID de la categoría debe ser mayor a cero");
        }

        String nombreLimpio = (nombre != null && !nombre.isBlank()) ? nombre.trim() : null;
        List<Producto> productos;

        if (categoriaId != null) {
            productos = productoRepository.findByCategoria_IdCategoria(categoriaId);
        } else if (nombreLimpio != null) {
            productos = productoRepository.findByNombreContainingIgnoreCase(nombreLimpio);
        } else if (Boolean.TRUE.equals(disponibles)) {
            productos = productoRepository.findByStockGreaterThan(0);
        } else if (Boolean.FALSE.equals(disponibles)) {
            productos = productoRepository.findByStockLessThanEqual(0);
        } else {
            productos = productoRepository.findAll();
        }

        return productos.stream()
                .filter(p -> categoriaId == null || (p.getCategoria() != null && categoriaId.equals(p.getCategoria().getIdCategoria())))
                .filter(p -> nombreLimpio == null || (p.getNombre() != null && p.getNombre().toLowerCase().contains(nombreLimpio.toLowerCase())))
                .filter(p -> cumpleFiltroDisponibles(p, disponibles))
                .map(this::mapearAResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductoResponseDTO obtenerPorId(Integer idProducto) {
        validarId(idProducto, "El ID del producto es obligatorio y debe ser mayor a cero");
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto));
        return mapearAResponse(producto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponseDTO> listarPorCategoria(Integer categoriaId) {
        validarId(categoriaId, "El ID de la categoría es obligatorio y debe ser mayor a cero");
        if (!categoriaRepository.existsById(categoriaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada con ID: " + categoriaId);
        }
        return productoRepository.findByCategoria_IdCategoria(categoriaId).stream()
                .map(this::mapearAResponse)
                .toList();
    }

    @Override
    public ProductoResponseDTO crearProducto(ProductoRequestDTO request) {
        validarDatosProducto(request);

        Categoria categoria = categoriaRepository.findById(request.getCategoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría especificada no existe"));

        Producto producto = new Producto();
        producto.setNombre(request.getNombre().trim());
        producto.setDescripcion(request.getDescripcion().trim());
        producto.setPrecio(normalizarPrecio(request.getPrecio()));
        producto.setStock(request.getStock());
        producto.setCategoria(categoria);

        return mapearAResponse(productoRepository.save(producto));
    }

    @Override
    public ProductoResponseDTO actualizarProducto(Integer idProducto, ProductoRequestDTO request) {
        validarId(idProducto, "El ID del producto es obligatorio y debe ser mayor a cero");
        validarDatosProducto(request);

        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto));

        Categoria categoria = categoriaRepository.findById(request.getCategoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría especificada no existe"));

        producto.setNombre(request.getNombre().trim());
        producto.setDescripcion(request.getDescripcion().trim());
        producto.setPrecio(normalizarPrecio(request.getPrecio()));
        producto.setStock(request.getStock());
        producto.setCategoria(categoria);

        return mapearAResponse(productoRepository.save(producto));
    }

    @Override
    public ProductoResponseDTO actualizarStock(Integer idProducto, Integer nuevoStock) {
        validarId(idProducto, "El ID del producto es obligatorio y debe ser mayor a cero");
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
        validarId(idProducto, "El ID del producto es obligatorio y debe ser mayor a cero");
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
        if (request.getNombre().trim().length() > MAX_NOMBRE_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del producto no puede exceder 45 caracteres");
        }
        if (request.getDescripcion() == null || request.getDescripcion().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La descripción del producto es obligatoria");
        }
        validarId(request.getCategoriaId(), "El ID de la categoría es obligatorio y debe ser mayor a cero");
        if (request.getPrecio() == null || request.getPrecio().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio debe ser mayor a 0");
        }
        BigDecimal precioNormalizado = normalizarPrecio(request.getPrecio());
        if (precioNormalizado.compareTo(MAX_PRECIO) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio excede el límite permitido");
        }
        if (request.getStock() == null || request.getStock() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El stock no puede ser negativo");
        }
    }

    private void validarId(Integer id, String mensaje) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
        }
    }

    private BigDecimal normalizarPrecio(BigDecimal precio) {
        return precio.setScale(2, RoundingMode.HALF_UP);
    }

    private boolean cumpleFiltroDisponibles(Producto producto, Boolean disponibles) {
        if (disponibles == null) {
            return true;
        }
        int stockActual = producto.getStock() != null ? producto.getStock() : 0;
        return disponibles ? stockActual > 0 : stockActual <= 0;
    }

    private ProductoResponseDTO mapearAResponse(Producto p) {
        Integer categoriaId = p.getCategoria() != null ? p.getCategoria().getIdCategoria() : null;
        String categoriaNombre = p.getCategoria() != null ? p.getCategoria().getNombre() : null;
        return new ProductoResponseDTO(
                p.getIdProducto(),
                p.getNombre(),
                p.getDescripcion(),
                p.getPrecio(),
                p.getStock(),
                categoriaId,
                categoriaNombre
        );
    }
}
