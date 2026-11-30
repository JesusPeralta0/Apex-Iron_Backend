package com.apexiron.ecommerce.service;

import com.apexiron.ecommerce.model.Categoria;
import com.apexiron.ecommerce.repository.CategoriaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    public List<Categoria> listar() {
        return categoriaRepository.findAll();
    }

    public Optional<Categoria> buscarPorId(Integer id) {
        return categoriaRepository.findById(id);
    }

    public Categoria crear(Categoria categoria) {
        return categoriaRepository.save(categoria);
    }

    public Optional<Categoria> actualizar(Integer id, Categoria datos) {
        return categoriaRepository.findById(id).map(existente -> {
            existente.setCategoria(datos.getCategoria());
            existente.setNombre(datos.getNombre());
            existente.setDescripcion(datos.getDescripcion());
            return categoriaRepository.save(existente);
        });
    }

    @Transactional
    public boolean eliminar(Integer id) {
        return categoriaRepository.findById(id).map(categoria -> {
            if (!categoria.getProductos().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "No se puede eliminar una categoría que tiene productos asociados");
            }
            categoriaRepository.delete(categoria);
            return true;
        }).orElse(false);
    }
}
