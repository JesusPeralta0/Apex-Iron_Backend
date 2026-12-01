package com.apexiron.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.UsuarioRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.dto.UsuarioUpdateRequestDTO;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.PedidoRepository;
import com.apexiron.ecommerce.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

  @Mock
  private UsuarioRepository usuarioRepository;

  @Mock
  private PedidoRepository pedidoRepository;

  @Mock
  private PasswordEncoder passwordEncoder;

  @InjectMocks
  private UsuarioService usuarioService;

  @Test
  @DisplayName("getUsuarios devuelve todos los usuarios convertidos a DTO")
  void getUsuariosDevuelveLista() {
    Usuario u1 = crearUsuario(1, "Carlos", "carlos@apexiron.com", "Clave2026!");
    Usuario u2 = crearUsuario(2, "Ana", "ana@apexiron.com", "OtraClave2026!");
    when(usuarioRepository.findAll()).thenReturn(List.of(u1, u2));

    List<UsuarioResponseDTO> resultado = usuarioService.getUsuarios();

    assertEquals(2, resultado.size());
    assertEquals("carlos@apexiron.com", resultado.get(0).correo());
    assertEquals("ana@apexiron.com", resultado.get(1).correo());
  }

  @Test
  @DisplayName("getUsuarioById devuelve DTO cuando existe y valida IDs invalidos o inexistentes")
  void getUsuarioByIdCasos() {
    Usuario existente = crearUsuario(1, "Carlos", "carlos@apexiron.com", "Clave2026!");
    when(usuarioRepository.findById(1)).thenReturn(Optional.of(existente));

    UsuarioResponseDTO dto = usuarioService.getUsuarioById(1);
    assertEquals(1, dto.id());
    assertEquals("Carlos", dto.nombre());

    ResponseStatusException exNull = assertThrows(
        ResponseStatusException.class, () -> usuarioService.getUsuarioById(null));
    assertEquals(HttpStatus.BAD_REQUEST, exNull.getStatusCode());

    ResponseStatusException exCero = assertThrows(
        ResponseStatusException.class, () -> usuarioService.getUsuarioById(0));
    assertEquals(HttpStatus.BAD_REQUEST, exCero.getStatusCode());

    when(usuarioRepository.findById(99)).thenReturn(Optional.empty());
    ResponseStatusException exNotFound = assertThrows(
        ResponseStatusException.class, () -> usuarioService.getUsuarioById(99));
    assertEquals(HttpStatus.NOT_FOUND, exNotFound.getStatusCode());
  }

  @Test
  @DisplayName("addUsuario normaliza correo antes de validar duplicados y guarda correctamente")
  void addUsuarioNormalizaCorreoYGuarda() {
    UsuarioRequestDTO request = new UsuarioRequestDTO(
        "  Carlos  ",
        "  Estrada ",
        "  Carlos@ApexIron.COM ",
        "ApexIron2026!",
        " 5512345678 ",
        "  Av. Reforma 100 ");

    when(usuarioRepository.existsByCorreoIgnoreCase("carlos@apexiron.com")).thenReturn(false);
    when(passwordEncoder.encode("ApexIron2026!")).thenReturn("$2a$10$hashDePrueba");
    when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
      Usuario u = invocation.getArgument(0);
      asignarId(u, 10);
      return u;
    });

    UsuarioResponseDTO creado = usuarioService.addUsuario(request);

    ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
    verify(usuarioRepository).save(captor.capture());
    assertEquals("Carlos", captor.getValue().getNombre());
    assertEquals("Estrada", captor.getValue().getApellido());
    assertEquals("carlos@apexiron.com", captor.getValue().getCorreo());
    assertEquals("$2a$10$hashDePrueba", captor.getValue().getContrasena());
    assertEquals("5512345678", captor.getValue().getTelefono());
    assertEquals("Av. Reforma 100", captor.getValue().getDireccion());
    assertFalse(captor.getValue().getIsAdmin());

    assertEquals(10, creado.id());
    assertEquals("carlos@apexiron.com", creado.correo());
    assertFalse(creado.isAdmin());
  }

  @Test
  @DisplayName("addUsuario rechaza solicitud nula con 400 y correo duplicado o error de integridad con 409")
  void addUsuarioErrores() {
    ResponseStatusException exNull = assertThrows(
        ResponseStatusException.class, () -> usuarioService.addUsuario(null));
    assertEquals(HttpStatus.BAD_REQUEST, exNull.getStatusCode());
    verifyNoInteractions(usuarioRepository);

    UsuarioRequestDTO request = new UsuarioRequestDTO(
        "Carlos", "Estrada", "  CARLOS@apexiron.com ", "ApexIron2026!", "5512345678", "Av. Reforma 100");
    when(usuarioRepository.existsByCorreoIgnoreCase("carlos@apexiron.com")).thenReturn(true);

    ResponseStatusException exDuplicado = assertThrows(
        ResponseStatusException.class, () -> usuarioService.addUsuario(request));
    assertEquals(HttpStatus.CONFLICT, exDuplicado.getStatusCode());
    verify(usuarioRepository, never()).save(any());

    when(usuarioRepository.existsByCorreoIgnoreCase("carlos@apexiron.com")).thenReturn(false);
    when(passwordEncoder.encode("ApexIron2026!")).thenReturn("$2a$10$hashDePrueba");
    when(usuarioRepository.save(any(Usuario.class))).thenThrow(new DataIntegrityViolationException("unique"));

    ResponseStatusException exIntegridad = assertThrows(
        ResponseStatusException.class, () -> usuarioService.addUsuario(request));
    assertEquals(HttpStatus.CONFLICT, exIntegridad.getStatusCode());
  }

  @Test
  @DisplayName("updateUsuario conserva contrasena cuando se omite y permite conservar el mismo correo con distintas mayusculas")
  void updateUsuarioConservaContrasenaYMismoCorreo() {
    Usuario existente = crearUsuario(1, "Carlos", "Carlos@ApexIron.com", "ClaveOriginal1!");
    UsuarioUpdateRequestDTO request = new UsuarioUpdateRequestDTO(
        "  Carlos Actualizado ",
        "  Estrada ",
        " carlos@apexiron.com ",
        null,
        "5599887766",
        "  Nueva Direccion 50 ");

    when(usuarioRepository.findById(1)).thenReturn(Optional.of(existente));
    when(usuarioRepository.save(existente)).thenReturn(existente);

    UsuarioResponseDTO actualizado = usuarioService.updateUsuario(1, request);

    assertEquals("Carlos Actualizado", actualizado.nombre());
    assertEquals("carlos@apexiron.com", actualizado.correo());
    assertEquals("ClaveOriginal1!", existente.getContrasena());
    verify(usuarioRepository, never()).existsByCorreoIgnoreCase(any());
  }

  @Test
  @DisplayName("updateUsuario actualiza contrasena cuando se envia y rechaza conflicto de correo ajeno")
  void updateUsuarioActualizaContrasenaYValidaCorreoDuplicado() {
    Usuario existente = crearUsuario(1, "Carlos", "carlos@apexiron.com", "ClaveOriginal1!");
    UsuarioUpdateRequestDTO conNuevaClave = new UsuarioUpdateRequestDTO(
        "Carlos", "Estrada", "nuevo@apexiron.com", "NuevaClave2026!", "5599887766", "Dir 1");

    when(usuarioRepository.findById(1)).thenReturn(Optional.of(existente));
    when(usuarioRepository.existsByCorreoIgnoreCase("nuevo@apexiron.com")).thenReturn(false);
    when(passwordEncoder.encode("NuevaClave2026!")).thenReturn("$2a$10$nuevoHash");
    when(usuarioRepository.save(existente)).thenReturn(existente);

    UsuarioResponseDTO actualizado = usuarioService.updateUsuario(1, conNuevaClave);
    assertEquals("nuevo@apexiron.com", actualizado.correo());
    assertEquals("$2a$10$nuevoHash", existente.getContrasena());

    UsuarioUpdateRequestDTO correoOcupado = new UsuarioUpdateRequestDTO(
        "Carlos", "Estrada", "ocupado@apexiron.com", "", "5599887766", "Dir 1");
    when(usuarioRepository.existsByCorreoIgnoreCase("ocupado@apexiron.com")).thenReturn(true);

    ResponseStatusException exConflicto = assertThrows(
        ResponseStatusException.class, () -> usuarioService.updateUsuario(1, correoOcupado));
    assertEquals(HttpStatus.CONFLICT, exConflicto.getStatusCode());
  }

  @Test
  @DisplayName("deleteUsuario elimina cuando no tiene pedidos y devuelve 409 cuando tiene pedidos asociados")
  void deleteUsuarioCasos() {
    Usuario existente = crearUsuario(1, "Carlos", "carlos@apexiron.com", "Clave2026!");
    when(usuarioRepository.findById(1)).thenReturn(Optional.of(existente));
    when(pedidoRepository.existsByUsuario_Id(1)).thenReturn(false);

    usuarioService.deleteUsuario(1);
    verify(usuarioRepository).delete(existente);

    when(pedidoRepository.existsByUsuario_Id(1)).thenReturn(true);
    ResponseStatusException exConflicto = assertThrows(
        ResponseStatusException.class, () -> usuarioService.deleteUsuario(1));
    assertEquals(HttpStatus.CONFLICT, exConflicto.getStatusCode());

    ResponseStatusException exInvalido = assertThrows(
        ResponseStatusException.class, () -> usuarioService.deleteUsuario(-5));
    assertEquals(HttpStatus.BAD_REQUEST, exInvalido.getStatusCode());
  }

  private Usuario crearUsuario(Integer id, String nombre, String correo, String contrasena) {
    Usuario u = new Usuario(nombre, "Apellido", correo, contrasena, "5512345678", "Direccion 1");
    asignarId(u, id);
    return u;
  }

  private void asignarId(Usuario usuario, Integer id) {
    try {
      Field field = Usuario.class.getDeclaredField("id");
      field.setAccessible(true);
      field.set(usuario, id);
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException(e);
    }
  }
}
