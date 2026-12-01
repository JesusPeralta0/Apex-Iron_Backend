package com.apexiron.ecommerce.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.UsuarioRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.UsuarioRepository;
import com.apexiron.ecommerce.repository.PedidoRepository;

import jakarta.validation.Valid;

@Service
public class UsuarioService {
  private final UsuarioRepository repository;
  private final PedidoRepository pedidoRepository;

  @Autowired
  public UsuarioService(
          UsuarioRepository repository,
          PedidoRepository pedidoRepository) {
    this.repository = repository;
    this.pedidoRepository = pedidoRepository;
  }

  public List<UsuarioResponseDTO> getUsuarios() {
    List<Usuario> usuarios = repository.findAll();
    List<UsuarioResponseDTO> usuariosDto = new ArrayList<>();

    usuarios.forEach(usuario -> usuariosDto.add(
        new UsuarioResponseDTO(
            usuario.getId(),
            usuario.getNombre(),
            usuario.getApellido(),
            usuario.getCorreo(),
            usuario.getTelefono(),
            usuario.getDireccion(),
            usuario.getIsAdmin())));
    return usuariosDto;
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

  public UsuarioResponseDTO updateUsuario(Integer id, UsuarioRequestDTO input) {

    Usuario usuario = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado."));

    String correo = input.correo().trim().toLowerCase();

    if (!usuario.getCorreo().equals(correo)
            && repository.existsByCorreo(correo)) {
      throw new ResponseStatusException(
              HttpStatus.CONFLICT,
              "El correo ya está registrado.");
    }

    usuario.setNombre(input.nombre().trim());
    usuario.setApellido(input.apellido().trim());
    usuario.setCorreo(correo);
    usuario.setContrasena(input.contrasena());
    usuario.setTelefono(input.telefono());
    usuario.setDireccion(input.direccion().trim());

    Usuario actualizado = repository.save(usuario);

    return new UsuarioResponseDTO(
            actualizado.getId(),
            actualizado.getNombre(),
            actualizado.getApellido(),
            actualizado.getCorreo(),
            actualizado.getTelefono(),
            actualizado.getDireccion(),
            actualizado.getIsAdmin());
  }

  public void deleteUsuario(Integer id) {

    Usuario usuario = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado."));

    if (!pedidoRepository.findByUsuario_Id(id).isEmpty()) {
      throw new ResponseStatusException(
              HttpStatus.CONFLICT,
              "No se puede eliminar el usuario porque tiene pedidos asociados.");
    }

    repository.delete(usuario);
  }



  /**
   * Registra un nuevo usuario en el sistema.
   * 
   * En caso de éxito devuelve un objeto con los datos
   * no sensibles del usuario creado.
   *
   * @param input datos del usuario a registrar
   * @return el usuario registrado
   * @throws IllegalArgumentException si el objeto recibido es null
   * @throws ResponseStatusException si el correo ya está registrado
   *         o hay una violación de las restricciones de integridad
   *         de la base de datos
   */
  public UsuarioResponseDTO addUsuario(@Valid @RequestBody UsuarioRequestDTO input) {
    if (input == null)
      throw new IllegalArgumentException("Se requiere un usuario");

    if (repository.existsByCorreo(input.correo()))
      throw new ResponseStatusException(
        HttpStatus.CONFLICT, "El correo ya está registrado"
      );

    try {
      Usuario usuario = new Usuario();

      usuario.setNombre(input.nombre().trim());
      usuario.setApellido(input.apellido().trim());
      usuario.setCorreo(input.correo().trim().toLowerCase());
      // usuario.setContrasena(passwordEncoder.encode(input.contrasena()));
      usuario.setContrasena(input.contrasena());
      usuario.setTelefono(input.telefono());
      usuario.setDireccion(input.direccion().trim());

      Usuario guardado = repository.save(usuario);

      return new UsuarioResponseDTO(
        guardado.getId(),
        guardado.getNombre(),
        guardado.getApellido(),
        guardado.getCorreo(),
        guardado.getTelefono(),
        guardado.getDireccion(),
        guardado.getIsAdmin());
    } catch (DataIntegrityViolationException e) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "No fue posible registrar el usuario debido a una restricción de integridad",
            e
        );
    }
  }
}
