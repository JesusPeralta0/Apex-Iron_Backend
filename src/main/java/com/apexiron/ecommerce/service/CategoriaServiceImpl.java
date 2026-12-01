package com.apexiron.ecommerce.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.CategoriaRequestDTO;
import com.apexiron.ecommerce.dto.CategoriaResponseDTO;
import com.apexiron.ecommerce.model.Categoria;
import com.apexiron.ecommerce.repository.CategoriaRepository;
import com.apexiron.ecommerce.repository.ProductoRepository;

// implementacion del servicio de categorias
@Service
@Transactional
public class CategoriaServiceImpl implements CategoriaService {

    private static final int MAX_CATEGORIA_LENGTH = 80;
    private static final int MAX_NOMBRE_LENGTH = 45;

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CategoriaServiceImpl(
            CategoriaRepository categoriaRepository,
            ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaResponseDTO> obtenerTodos() {
        return categoriaRepository.findAll()
                .stream()
                .map(this::convertirADto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CategoriaResponseDTO obtenerPorId(Integer idCategoria) {
        Categoria categoria = buscarCategoriaExistente(idCategoria);
        return convertirADto(categoria);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaResponseDTO> obtenerPorCategoria(String categoria) {
        String categoriaValida = validarTexto(categoria, "categoria", MAX_CATEGORIA_LENGTH);
        return categoriaRepository.findByCategoria(categoriaValida)
                .stream()
                .map(this::convertirADto)
                .toList();
    }

    @Override
    public CategoriaResponseDTO crear(CategoriaRequestDTO request) {
        validarSolicitud(request);

        String categoria = validarTexto(request.getCategoria(), "categoria", MAX_CATEGORIA_LENGTH);
        String nombre = validarTexto(request.getNombre(), "nombre", MAX_NOMBRE_LENGTH);
        String descripcion = validarDescripcion(request.getDescripcion());

        Categoria nuevaCategoria = new Categoria(categoria, nombre, descripcion);
        Categoria guardada = categoriaRepository.save(nuevaCategoria);
        return convertirADto(guardada);
    }

    @Override
    public CategoriaResponseDTO actualizar(Integer idCategoria, CategoriaRequestDTO request) {
        validarSolicitud(request);

        Categoria categoriaExistente = buscarCategoriaExistente(idCategoria);
        categoriaExistente.setCategoria(validarTexto(request.getCategoria(), "categoria", MAX_CATEGORIA_LENGTH));
        categoriaExistente.setNombre(validarTexto(request.getNombre(), "nombre", MAX_NOMBRE_LENGTH));
        categoriaExistente.setDescripcion(validarDescripcion(request.getDescripcion()));

        Categoria actualizada = categoriaRepository.save(categoriaExistente);
        return convertirADto(actualizada);
    }

    @Override
    public void eliminar(Integer idCategoria) {
        Categoria categoriaExistente = buscarCategoriaExistente(idCategoria);
        if (productoRepository.existsByCategoria_IdCategoria(idCategoria)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar una categoria que tiene productos asociados");
        }
        categoriaRepository.delete(categoriaExistente);
    }

    // valida que la solicitud no venga vacia
    private void validarSolicitud(CategoriaRequestDTO request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos de la categoria son obligatorios");
        }
    }

    // valida que un texto obligatorio no este vacio ni supere el limite de su columna
    private String validarTexto(String valor, String campo, int maximo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo " + campo + " es obligatorio");
        }
        String limpio = valor.trim();
        if (limpio.length() > maximo) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El campo " + campo + " no puede exceder " + maximo + " caracteres");
        }
        return limpio;
    }

    // valida que la descripcion venga informada (columna TEXT, sin limite corto)
    private String validarDescripcion(String descripcion) {
        if (descripcion == null || descripcion.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo descripcion es obligatorio");
        }
        return descripcion.trim();
    }

    // busca la categoria en base de datos o lanza error si no existe
    private Categoria buscarCategoriaExistente(Integer idCategoria) {
        if (idCategoria == null || idCategoria <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El id de la categoria es obligatorio y debe ser mayor a cero");
        }
        return categoriaRepository.findById(idCategoria)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria no encontrada"));
    }

    // convierte la entidad categoria al objeto de respuesta
    private CategoriaResponseDTO convertirADto(Categoria categoria) {
        return new CategoriaResponseDTO(
                categoria.getIdCategoria(),
                categoria.getCategoria(),
                categoria.getNombre(),
                categoria.getDescripcion()
        );
    }
}