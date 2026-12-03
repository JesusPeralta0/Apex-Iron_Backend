package com.apexiron.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.CategoriaRequestDTO;
import com.apexiron.ecommerce.dto.CategoriaResponseDTO;
import com.apexiron.ecommerce.model.Categoria;
import com.apexiron.ecommerce.repository.CategoriaRepository;
import com.apexiron.ecommerce.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceImplTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private CategoriaServiceImpl categoriaService;

    private Categoria crearCategoria(Integer id, String tipo, String nombre, String descripcion) {
        Categoria categoria = new Categoria(tipo, nombre, descripcion);
        ReflectionTestUtils.setField(categoria, "idCategoria", id);
        return categoria;
    }

    @Test
    @DisplayName("obtenerTodos devuelve todas las categorias mapeadas a DTO")
    void obtenerTodosDevuelveLista() {
        Categoria c1 = crearCategoria(1, "Equipamiento", "Pesas", "Discos y mancuernas");
        Categoria c2 = crearCategoria(2, "Suplementos", "Proteinas", "Proteinas de suero");
        when(categoriaRepository.findAll()).thenReturn(List.of(c1, c2));

        List<CategoriaResponseDTO> resultado = categoriaService.obtenerTodos();

        assertEquals(2, resultado.size());
        assertEquals(1, resultado.get(0).getIdCategoria());
        assertEquals("Pesas", resultado.get(0).getNombre());
        assertEquals("Suplementos", resultado.get(1).getCategoria());
    }

    @Test
    @DisplayName("obtenerPorId devuelve DTO cuando existe y 400/404 en casos invalidos")
    void obtenerPorIdCasos() {
        ResponseStatusException badId = assertThrows(
                ResponseStatusException.class, () -> categoriaService.obtenerPorId(0));
        assertEquals(HttpStatus.BAD_REQUEST, badId.getStatusCode());

        when(categoriaRepository.findById(99)).thenReturn(Optional.empty());
        ResponseStatusException notFound = assertThrows(
                ResponseStatusException.class, () -> categoriaService.obtenerPorId(99));
        assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode());

        Categoria existente = crearCategoria(1, "Equipamiento", "Pesas", "Discos");
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(existente));

        CategoriaResponseDTO dto = categoriaService.obtenerPorId(1);
        assertEquals(1, dto.getIdCategoria());
        assertEquals("Pesas", dto.getNombre());
    }

    @Test
    @DisplayName("obtenerPorCategoria limpia espacios y consulta el repositorio")
    void obtenerPorCategoriaFiltra() {
        Categoria c1 = crearCategoria(1, "Equipamiento", "Pesas", "Discos");
        when(categoriaRepository.findByCategoria("Equipamiento")).thenReturn(List.of(c1));

        List<CategoriaResponseDTO> resultado = categoriaService.obtenerPorCategoria("  Equipamiento  ");

        assertEquals(1, resultado.size());
        assertEquals("Pesas", resultado.get(0).getNombre());
    }

    @Test
    @DisplayName("crear valida, limpia espacios y guarda la categoria")
    void crearExitoso() {
        CategoriaRequestDTO request = new CategoriaRequestDTO(
                "  Suplementos  ", "  Creatinas  ", "  Creatina monohidratada  ");

        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(inv -> {
            Categoria guardada = inv.getArgument(0);
            ReflectionTestUtils.setField(guardada, "idCategoria", 5);
            return guardada;
        });

        CategoriaResponseDTO response = categoriaService.crear(request);

        assertEquals(5, response.getIdCategoria());
        assertEquals("Suplementos", response.getCategoria());
        assertEquals("Creatinas", response.getNombre());
        assertEquals("Creatina monohidratada", response.getDescripcion());
    }

    @Test
    @DisplayName("crear rechaza request nulo, campos vacios y longitudes mayores al esquema")
    void crearValidaciones() {
        ResponseStatusException nulo = assertThrows(
                ResponseStatusException.class, () -> categoriaService.crear(null));
        assertEquals(HttpStatus.BAD_REQUEST, nulo.getStatusCode());

        ResponseStatusException categoriaLarga = assertThrows(
                ResponseStatusException.class,
                () -> categoriaService.crear(new CategoriaRequestDTO("A".repeat(81), "Pesas", "Desc")));
        assertEquals(HttpStatus.BAD_REQUEST, categoriaLarga.getStatusCode());

        ResponseStatusException nombreLargo = assertThrows(
                ResponseStatusException.class,
                () -> categoriaService.crear(new CategoriaRequestDTO("Equipamiento", "B".repeat(81), "Desc")));
        assertEquals(HttpStatus.BAD_REQUEST, nombreLargo.getStatusCode());

        ResponseStatusException descripcionVacia = assertThrows(
                ResponseStatusException.class,
                () -> categoriaService.crear(new CategoriaRequestDTO("Equipamiento", "Pesas", "   ")));
        assertEquals(HttpStatus.BAD_REQUEST, descripcionVacia.getStatusCode());

        verify(categoriaRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar modifica los campos de una categoria existente")
    void actualizarExitoso() {
        Categoria existente = crearCategoria(1, "Equipamiento", "Pesas", "Descripcion vieja");
        CategoriaRequestDTO request = new CategoriaRequestDTO(
                "Equipamiento", "Mancuernas", "Mancuernas hexagonales");

        when(categoriaRepository.findById(1)).thenReturn(Optional.of(existente));
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));

        CategoriaResponseDTO response = categoriaService.actualizar(1, request);

        assertEquals(1, response.getIdCategoria());
        assertEquals("Mancuernas", response.getNombre());
        assertEquals("Mancuernas hexagonales", response.getDescripcion());
    }

    @Test
    @DisplayName("eliminar devuelve 409 Conflict si existen productos asociados")
    void eliminarConProductosAsociadosDevuelve409() {
        Categoria existente = crearCategoria(1, "Equipamiento", "Pesas", "Discos");
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(existente));
        when(productoRepository.existsByCategoria_IdCategoria(1)).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class, () -> categoriaService.eliminar(1));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(categoriaRepository, never()).delete(any());
    }

    @Test
    @DisplayName("eliminar borra la categoria cuando existe y no tiene productos")
    void eliminarExitoso() {
        Categoria existente = crearCategoria(1, "Equipamiento", "Pesas", "Discos");
        when(categoriaRepository.findById(1)).thenReturn(Optional.of(existente));
        when(productoRepository.existsByCategoria_IdCategoria(1)).thenReturn(false);

        categoriaService.eliminar(1);

        verify(categoriaRepository).delete(existente);
    }
}
