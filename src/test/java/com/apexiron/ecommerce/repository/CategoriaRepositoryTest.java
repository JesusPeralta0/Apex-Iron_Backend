package com.apexiron.ecommerce.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import com.apexiron.ecommerce.model.Categoria;

@DataJpaTest
class CategoriaRepositoryTest {

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    @DisplayName("findByCategoria devuelve solo las categorias del grupo indicado")
    void findByCategoriaFiltraCorrectamente() {
        categoriaRepository.save(new Categoria("Equipamiento", "Pesas", "Discos y mancuernas"));
        categoriaRepository.save(new Categoria("Equipamiento", "Cardio", "Equipos cardiovasculares"));
        categoriaRepository.save(new Categoria("Suplementos", "Proteinas", "Suero y caseina"));
        categoriaRepository.flush();

        List<Categoria> equipamiento = categoriaRepository.findByCategoria("Equipamiento");
        List<Categoria> inexistente = categoriaRepository.findByCategoria("Ropa");

        assertEquals(2, equipamiento.size());
        assertTrue(equipamiento.stream().allMatch(c -> "Equipamiento".equals(c.getCategoria())));
        assertTrue(inexistente.isEmpty());
    }
}
