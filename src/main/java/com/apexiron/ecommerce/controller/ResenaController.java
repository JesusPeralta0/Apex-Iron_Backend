package com.apexiron.ecommerce.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.apexiron.ecommerce.dto.ResenaRequestDTO;
import com.apexiron.ecommerce.dto.ResenaResponseDTO;
import com.apexiron.ecommerce.service.ResenaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/productos/{idProducto}/resenas")
public class ResenaController {

  private final ResenaService resenaService;

  public ResenaController(ResenaService resenaService) {
    this.resenaService = resenaService;
  }

  @GetMapping
  public ResponseEntity<List<ResenaResponseDTO>> listarPorProducto(
      @PathVariable("idProducto") Integer idProducto) {
    return ResponseEntity.ok(resenaService.listarPorProducto(idProducto));
  }

  @PostMapping
  public ResponseEntity<ResenaResponseDTO> crearResena(
      @PathVariable("idProducto") Integer idProducto,
      @Valid @RequestBody ResenaRequestDTO request) {
    ResenaResponseDTO creada = resenaService.crearResena(idProducto, request);
    return ResponseEntity.status(HttpStatus.CREATED).body(creada);
  }

  @DeleteMapping("/{idResena}")
  public ResponseEntity<Void> eliminarResena(
      @PathVariable("idProducto") Integer idProducto,
      @PathVariable("idResena") Integer idResena) {
    resenaService.eliminarResena(idProducto, idResena);
    return ResponseEntity.noContent().build();
  }
}
