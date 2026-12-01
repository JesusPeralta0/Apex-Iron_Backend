package com.apexiron.ecommerce.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.apexiron.ecommerce.dto.CategoriaRequestDTO;
import com.apexiron.ecommerce.dto.CategoriaResponseDTO;
import com.apexiron.ecommerce.service.CategoriaService;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public ResponseEntity<List<CategoriaResponseDTO>> listar() {
        return ResponseEntity.ok(categoriaService.obtenerTodos());
    }

    @GetMapping("/{idCategoria}")
    public ResponseEntity<CategoriaResponseDTO> obtener(@PathVariable("idCategoria") Integer idCategoria) {
        return ResponseEntity.ok(categoriaService.obtenerPorId(idCategoria));
    }

    @GetMapping("/tipo/{categoria}")
    public ResponseEntity<List<CategoriaResponseDTO>> listarPorTipo(@PathVariable("categoria") String categoria) {
        return ResponseEntity.ok(categoriaService.obtenerPorCategoria(categoria));
    }

    @PostMapping
    public ResponseEntity<CategoriaResponseDTO> crear(@RequestBody CategoriaRequestDTO request) {
        CategoriaResponseDTO creada = categoriaService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/{idCategoria}")
    public ResponseEntity<CategoriaResponseDTO> actualizar(
            @PathVariable("idCategoria") Integer idCategoria,
            @RequestBody CategoriaRequestDTO request) {
        return ResponseEntity.ok(categoriaService.actualizar(idCategoria, request));
    }

    @DeleteMapping("/{idCategoria}")
    public ResponseEntity<Void> eliminar(@PathVariable("idCategoria") Integer idCategoria) {
        categoriaService.eliminar(idCategoria);
        return ResponseEntity.noContent().build();
    }
}
