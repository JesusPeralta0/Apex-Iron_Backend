package com.apexiron.ecommerce.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.UsuarioRepository;

@Service
public class UsuarioService {
  private final UsuarioRepository repository;

  @Autowired
  public UsuarioService(UsuarioRepository repository) {
    this.repository = repository;
  }

  
  public List<Usuario> getUsuarios() {
    return repository.findAll();
  }

  public UsuarioResponseDTO getUsuarioById(Integer id) {
    Usuario usuario = repository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Usuario no encontrado."));

    return new UsuarioResponseDTO(
        usuario.getId(),
        usuario.getNombre(),
        usuario.getApellido(),
        usuario.getCorreo(),
        usuario.getTelefono(),
        usuario.getDireccion(),
        usuario.getIsAdmin());
  }

  /**
   * Registra un nuevo usuario en el sistema.
   *
   * En caso de éxito devuelve el usuario creado.
   *
   * Si se produce una violación de las restricciones
   * de integridad de la base de datos, se devolverá un
   * {@code ResponseStatusException}.
   *
   * Si falta algún dato o no hay cuerpo, devolverá 
   * {@code IllegalArgumentException}.
   *
   * @param input datos del usuario a registrar
   * @return El usaurio registrado
   */
  public Usuario addUsuario(Usuario input) {
    if (input == null) {
      throw new IllegalArgumentException("Se requiere un usuario.");
    }

    String nombre = input.getNombre();
    String apellido = input.getApellido();
    String correo = input.getCorreo();
    String contrasena = input.getContrasena();
    String telefono = input.getTelefono();
    String direccion = input.getDireccion();

    if (nombre == null || nombre.isBlank()
        || apellido == null || apellido.isBlank()
        || correo == null || correo.isBlank()
        || contrasena == null || contrasena.isBlank()
        || telefono == null || telefono.isBlank()
        || direccion == null || direccion.isBlank()) {
      throw new IllegalArgumentException("Hay valores vacíos en el usuario.");
    }

    boolean existe = repository.existsByCorreo(correo);
    if (existe) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Ya existe un usuario con ese correo.");
    }

    Usuario nuevoUsuario = new Usuario(
        nombre, apellido, correo, contrasena, telefono, direccion);
    return repository.save(nuevoUsuario);
  }
}
