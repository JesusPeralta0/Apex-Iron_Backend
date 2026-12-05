package com.apexiron.ecommerce.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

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
import com.apexiron.ecommerce.repository.ProductoImagenRepository;
import com.apexiron.ecommerce.repository.ProductoRepository;

@Service
@Transactional
public class ProductoServiceImpl implements ProductoService {

    private static final int MIN_NOMBRE_LENGTH = 3;
    private static final int MAX_NOMBRE_LENGTH = 150;
    private static final int MAX_MARCA_LENGTH = 60;
    private static final int MAX_MODELO_LENGTH = 80;
    private static final int MAX_URL_IMAGEN_LENGTH = 500;
    private static final BigDecimal MAX_PRECIO = new BigDecimal("99999999.99");
    private static final BigDecimal MIN_CALIFICACION = new BigDecimal("1.0");
    private static final BigDecimal MAX_CALIFICACION = new BigDecimal("5.0");
    private static final String PREFIJO_UPLOAD_LOCAL = "/uploads/productos/";

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final ProductoImagenRepository productoImagenRepository;
    private final ImagenStorageService imagenStorageService;

    public ProductoServiceImpl(
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            DetallePedidoRepository detallePedidoRepository,
            ProductoImagenRepository productoImagenRepository,
            ImagenStorageService imagenStorageService) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.detallePedidoRepository = detallePedidoRepository;
        this.productoImagenRepository = productoImagenRepository;
        this.imagenStorageService = imagenStorageService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponseDTO> listarProductos(Integer categoriaId, String nombre, Boolean disponibles) {
        if (categoriaId != null) {
            validarId(categoriaId, "El ID de la categoría debe ser mayor a cero");
        }

        String textoLimpio = (nombre != null && !nombre.isBlank()) ? nombre.trim() : null;
        List<Producto> productos;

        if (categoriaId != null) {
            productos = productoRepository.findByCategoria_IdCategoria(categoriaId);
        } else if (textoLimpio != null) {
            productos = productoRepository.buscarPorTexto(textoLimpio);
        } else if (Boolean.TRUE.equals(disponibles)) {
            productos = productoRepository.findByStockGreaterThan(0);
        } else if (Boolean.FALSE.equals(disponibles)) {
            productos = productoRepository.findByStockLessThanEqual(0);
        } else {
            productos = productoRepository.findAll();
        }

        return productos.stream()
                .filter(p -> categoriaId == null || (p.getCategoria() != null && categoriaId.equals(p.getCategoria().getIdCategoria())))
                .filter(p -> coincideConTexto(p, textoLimpio))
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
        List<String> imagenesLimpias = validarYLimpiarImagenes(request.getImagenes());

        Categoria categoria = categoriaRepository.findById(request.getCategoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría especificada no existe"));

        Producto producto = new Producto();
        producto.setNombre(request.getNombre().trim());
        producto.setDescripcion(request.getDescripcion().trim());
        producto.setCaracteristicasTecnicas(normalizarCaracteristicasTecnicas(request.getCaracteristicasTecnicas()));
        producto.setPrecio(normalizarPrecio(request.getPrecio()));
        producto.setStock(request.getStock());
        producto.setMarca(request.getMarca().trim());
        producto.setModelo(request.getModelo().trim());
        producto.setCalificacion(normalizarCalificacion(request.getCalificacion()));
        producto.setCategoria(categoria);
        producto.reemplazarImagenes(imagenesLimpias);

        return mapearAResponse(productoRepository.save(producto));
    }

    @Override
    public ProductoResponseDTO actualizarProducto(Integer idProducto, ProductoRequestDTO request) {
        validarId(idProducto, "El ID del producto es obligatorio y debe ser mayor a cero");
        validarDatosProducto(request);
        List<String> imagenesLimpias = validarYLimpiarImagenes(request.getImagenes());

        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto));

        Categoria categoria = categoriaRepository.findById(request.getCategoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría especificada no existe"));

        List<String> urlsAnteriores = List.copyOf(producto.obtenerUrlsImagenes());

        producto.setNombre(request.getNombre().trim());
        producto.setDescripcion(request.getDescripcion().trim());
        producto.setCaracteristicasTecnicas(normalizarCaracteristicasTecnicas(request.getCaracteristicasTecnicas()));
        producto.setPrecio(normalizarPrecio(request.getPrecio()));
        producto.setStock(request.getStock());
        producto.setMarca(request.getMarca().trim());
        producto.setModelo(request.getModelo().trim());
        producto.setCalificacion(normalizarCalificacion(request.getCalificacion()));
        producto.setCategoria(categoria);
        producto.reemplazarImagenes(imagenesLimpias);

        Producto guardado = productoRepository.save(producto);
        productoRepository.flush();
        limpiarImagenesLocalesRemovidas(urlsAnteriores, imagenesLimpias);

        return mapearAResponse(guardado);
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
    public ProductoResponseDTO actualizarImagenes(Integer idProducto, List<String> imagenes) {
        validarId(idProducto, "El ID del producto es obligatorio y debe ser mayor a cero");
        List<String> imagenesLimpias = validarYLimpiarImagenes(imagenes);

        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto));

        List<String> urlsAnteriores = List.copyOf(producto.obtenerUrlsImagenes());
        producto.reemplazarImagenes(imagenesLimpias);

        Producto guardado = productoRepository.save(producto);
        productoRepository.flush();
        limpiarImagenesLocalesRemovidas(urlsAnteriores, imagenesLimpias);

        return mapearAResponse(guardado);
    }

    @Override
    public void eliminarProducto(Integer idProducto) {
        validarId(idProducto, "El ID del producto es obligatorio y debe ser mayor a cero");
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + idProducto));

        if (!detallePedidoRepository.findByProductoId(idProducto).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede eliminar el producto porque tiene pedidos asociados");
        }

        List<String> urlsAnteriores = List.copyOf(producto.obtenerUrlsImagenes());
        productoRepository.delete(producto);
        productoRepository.flush();
        limpiarImagenesLocalesRemovidas(urlsAnteriores, List.of());
    }

    private void validarDatosProducto(ProductoRequestDTO request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del producto son obligatorios");
        }
        if (request.getNombre() == null || request.getNombre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del producto es obligatorio");
        }
        String nombreLimpio = request.getNombre().trim();
        if (nombreLimpio.length() < MIN_NOMBRE_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del producto debe tener al menos " + MIN_NOMBRE_LENGTH + " caracteres");
        }
        if (nombreLimpio.length() > MAX_NOMBRE_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del producto no puede exceder " + MAX_NOMBRE_LENGTH + " caracteres");
        }
        if (request.getDescripcion() == null || request.getDescripcion().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La descripción del producto es obligatoria");
        }
        if (request.getMarca() == null || request.getMarca().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La marca del producto es obligatoria");
        }
        if (request.getMarca().trim().length() > MAX_MARCA_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La marca del producto no puede exceder " + MAX_MARCA_LENGTH + " caracteres");
        }
        if (request.getModelo() == null || request.getModelo().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El modelo del producto es obligatorio");
        }
        if (request.getModelo().trim().length() > MAX_MODELO_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El modelo del producto no puede exceder " + MAX_MODELO_LENGTH + " caracteres");
        }
        if (request.getCalificacion() != null) {
            if (request.getCalificacion().compareTo(MIN_CALIFICACION) < 0
                    || request.getCalificacion().compareTo(MAX_CALIFICACION) > 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La calificación debe estar entre 1.0 y 5.0");
            }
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

    private List<String> validarYLimpiarImagenes(List<String> imagenes) {
        if (imagenes == null || imagenes.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El producto debe incluir al menos una imagen válida");
        }
        List<String> limpias = new ArrayList<>();
        for (String url : imagenes) {
            if (url == null || url.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Todas las rutas o URLs de imagen deben ser válidas y no vacías");
            }
            String urlLimpia = url.trim();
            String lower = urlLimpia.toLowerCase(Locale.ROOT);
            if (lower.startsWith("data:")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "No se permiten imágenes en Base64; sube los archivos en /api/productos/imagenes o envía rutas/URLs válidas");
            }
            if (!(urlLimpia.startsWith("/") || lower.startsWith("http://") || lower.startsWith("https://"))) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cada imagen debe ser una ruta relativa que comience con '/' o una URL http(s)");
            }
            if (urlLimpia.length() > MAX_URL_IMAGEN_LENGTH) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La URL de imagen no puede exceder " + MAX_URL_IMAGEN_LENGTH + " caracteres");
            }
            limpias.add(urlLimpia);
        }
        return limpias;
    }

    private void limpiarImagenesLocalesRemovidas(List<String> urlsAnteriores, List<String> urlsNuevas) {
        if (urlsAnteriores == null || urlsAnteriores.isEmpty()) {
            return;
        }
        Set<String> nuevasSet = new HashSet<>(urlsNuevas != null ? urlsNuevas : List.of());
        for (String urlAnterior : urlsAnteriores) {
            if (urlAnterior != null
                    && urlAnterior.startsWith(PREFIJO_UPLOAD_LOCAL)
                    && !nuevasSet.contains(urlAnterior)
                    && !productoImagenRepository.existsByUrl(urlAnterior)) {
                imagenStorageService.eliminarSiEsLocal(urlAnterior);
            }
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

    private BigDecimal normalizarCalificacion(BigDecimal calificacion) {
        return calificacion != null ? calificacion.setScale(1, RoundingMode.HALF_UP) : null;
    }

    private String normalizarCaracteristicasTecnicas(String caracteristicasTecnicas) {
        if (caracteristicasTecnicas == null || caracteristicasTecnicas.isBlank()) {
            return null;
        }
        return caracteristicasTecnicas.trim();
    }

    private boolean coincideConTexto(Producto producto, String textoLimpio) {
        if (textoLimpio == null) {
            return true;
        }
        String needle = textoLimpio.toLowerCase(Locale.ROOT);
        return contiene(producto.getNombre(), needle)
                || contiene(producto.getMarca(), needle)
                || contiene(producto.getModelo(), needle);
    }

    private boolean contiene(String campo, String needle) {
        return campo != null && campo.toLowerCase(Locale.ROOT).contains(needle);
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
        String categoriaGrupo = p.getCategoria() != null ? p.getCategoria().getCategoria() : null;
        return new ProductoResponseDTO(
                p.getIdProducto(),
                p.getNombre(),
                p.getDescripcion(),
                p.getCaracteristicasTecnicas(),
                p.getPrecio(),
                p.getStock(),
                categoriaId,
                categoriaNombre,
                categoriaGrupo,
                p.getMarca(),
                p.getModelo(),
                p.getCalificacion(),
                p.obtenerUrlsImagenes()
        );
    }
}
