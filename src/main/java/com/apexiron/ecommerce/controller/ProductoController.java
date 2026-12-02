package com.apexiron.ecommerce.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.apexiron.ecommerce.dto.ImagenUploadResponseDTO;
import com.apexiron.ecommerce.dto.ProductoImagenesRequestDTO;
import com.apexiron.ecommerce.dto.ProductoRequestDTO;
import com.apexiron.ecommerce.dto.ProductoResponseDTO;
import com.apexiron.ecommerce.service.ImagenStorageService;
import com.apexiron.ecommerce.service.ProductoService;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService productoService;
    private final ImagenStorageService imagenStorageService;

    public ProductoController(
            ProductoService productoService,
            ImagenStorageService imagenStorageService) {
        this.productoService = productoService;
        this.imagenStorageService = imagenStorageService;
    }

    @GetMapping
    public ResponseEntity<List<ProductoResponseDTO>> listarProductos(
            @RequestParam(name = "categoriaId", required = false) Integer categoriaId,
            @RequestParam(name = "nombre", required = false) String nombre,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "disponibles", required = false) Boolean disponibles) {
        String filtroTexto = (q != null && !q.isBlank()) ? q : nombre;
        return ResponseEntity.ok(productoService.listarProductos(categoriaId, filtroTexto, disponibles));
    }

    @GetMapping("/{idProducto}")
    public ResponseEntity<ProductoResponseDTO> obtenerPorId(@PathVariable("idProducto") Integer idProducto) {
        return ResponseEntity.ok(productoService.obtenerPorId(idProducto));
    }

    @GetMapping("/categoria/{categoriaId}")
    public ResponseEntity<List<ProductoResponseDTO>> listarPorCategoria(@PathVariable("categoriaId") Integer categoriaId) {
        return ResponseEntity.ok(productoService.listarPorCategoria(categoriaId));
    }

    @PostMapping
    public ResponseEntity<ProductoResponseDTO> crearProducto(@RequestBody ProductoRequestDTO request) {
        ProductoResponseDTO creado = productoService.crearProducto(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    // sube una o varias imagenes de producto al almacenamiento del servidor y devuelve sus rutas publicas
    @PostMapping(value = "/imagenes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImagenUploadResponseDTO> subirImagenes(
            @RequestParam("files") List<MultipartFile> files) {
        List<String> urls = imagenStorageService.guardarImagenesProducto(files);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ImagenUploadResponseDTO(urls));
    }

    @PutMapping("/{idProducto}")
    public ResponseEntity<ProductoResponseDTO> actualizarProducto(
            @PathVariable("idProducto") Integer idProducto,
            @RequestBody ProductoRequestDTO request) {
        return ResponseEntity.ok(productoService.actualizarProducto(idProducto, request));
    }

    // reemplaza exclusivamente las imagenes ordenadas de un producto existente
    @PutMapping("/{idProducto}/imagenes")
    public ResponseEntity<ProductoResponseDTO> actualizarImagenes(
            @PathVariable("idProducto") Integer idProducto,
            @RequestBody ProductoImagenesRequestDTO request) {
        List<String> imagenes = request != null ? request.getImagenes() : null;
        return ResponseEntity.ok(productoService.actualizarImagenes(idProducto, imagenes));
    }

    @PatchMapping("/{idProducto}/stock")
    public ResponseEntity<ProductoResponseDTO> actualizarStock(
            @PathVariable("idProducto") Integer idProducto,
            @RequestParam("stock") Integer stock) {
        return ResponseEntity.ok(productoService.actualizarStock(idProducto, stock));
    }

    @DeleteMapping("/{idProducto}")
    public ResponseEntity<Void> eliminarProducto(@PathVariable("idProducto") Integer idProducto) {
        productoService.eliminarProducto(idProducto);
        return ResponseEntity.noContent().build();
    }
}
