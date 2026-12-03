package com.apexiron.ecommerce.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.UsuarioRequestDTO;
import com.apexiron.ecommerce.dto.UsuarioResponseDTO;
import com.apexiron.ecommerce.dto.UsuarioUpdateRequestDTO;
import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.PedidoRepository;
import com.apexiron.ecommerce.repository.UsuarioRepository;
import com.apexiron.ecommerce.security.SecurityUtils;

// se agrego manejo transaccional a nivel de clase para asegurar que las operaciones sobre usuarios sean consistentes en base de datos
@Service
@Transactional
public class UsuarioService {
  private final UsuarioRepository repository;
  private final PedidoRepository pedidoRepository;
  // se inyecto el codificador de contrasenas para almacenar todas las claves cifradas con bcrypt y nunca en texto plano
  private final PasswordEncoder passwordEncoder;

  @Autowired
  public UsuarioService(
          UsuarioRepository repository,
          PedidoRepository pedidoRepository,
          PasswordEncoder passwordEncoder) {
    this.repository = repository;
    this.pedidoRepository = pedidoRepository;
    this.passwordEncoder = passwordEncoder;
  }

  // se marco la consulta como solo lectura para mejorar el rendimiento y evitar cambios accidentales en la base de datos
  @Transactional(readOnly = true)
  public List<UsuarioResponseDTO> getUsuarios() {
    return repository.findAll()
            .stream()
            .map(this::toResponseDTO)
            .toList();
  }

  // se marco la consulta como solo lectura para mejorar el rendimiento y evitar cambios accidentales en la base de datos
  @Transactional(readOnly = true)
  public UsuarioResponseDTO getUsuarioById(Integer id) {
    // se valido el identificador antes de consultar porque un valor nulo o menor a uno causaba un error interno en lugar de una peticion invalida
    validarId(id);
    // se valido que solo el propietario de la cuenta o un administrador pueda consultar este perfil
    SecurityUtils.requireAdminOrOwner(id);

    Usuario usuario = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado."));

    return toResponseDTO(usuario);
  }

  // se cambio el parametro de entrada por el dto de actualizacion porque la contrasena debe ser opcional al editar un usuario
  public UsuarioResponseDTO updateUsuario(Integer id, UsuarioUpdateRequestDTO input) {
    // se valido el identificador antes de consultar porque un valor nulo o menor a uno causaba un error interno en lugar de una peticion invalida
    validarId(id);
    // se valido que solo el propietario de la cuenta o un administrador pueda modificar este perfil
    SecurityUtils.requireAdminOrOwner(id);

    // se valido que la solicitud no llegue nula para devolver un error de peticion invalida y evitar fallos inesperados
    if (input == null) {
      throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
              "Los datos del usuario son obligatorios.");
    }

    Usuario usuario = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado."));

    String correo = input.correo().trim().toLowerCase();

    // se cambio la comparacion de correo para ignorar mayusculas y minusculas porque un correo previo guardado con mayusculas podia causar conflictos falsos o duplicados
    if (!usuario.getCorreo().equalsIgnoreCase(correo)
            && repository.existsByCorreoIgnoreCase(correo)) {
      throw new ResponseStatusException(
              HttpStatus.CONFLICT,
              "El correo ya está registrado.");
    }

    usuario.setNombre(input.nombre().trim());
    usuario.setApellido(input.apellido().trim());
    usuario.setCorreo(correo);
    // se actualizo la contrasena solo cuando llega informada para permitir editar el perfil sin obligar al usuario a reenviar su clave
    if (input.contrasena() != null && !input.contrasena().isBlank()) {
      // se cifro la nueva contrasena con bcrypt antes de guardarla en base de datos
      usuario.setContrasena(passwordEncoder.encode(input.contrasena()));
    }
    usuario.setTelefono(input.telefono().trim());
    usuario.setDireccion(input.direccion().trim());

    // se protegio el guardado frente a errores de integridad para devolver un conflicto controlado en caso de correos duplicados concurrentes
    try {
      Usuario actualizado = repository.save(usuario);
      return toResponseDTO(actualizado);
    } catch (DataIntegrityViolationException e) {
      throw new ResponseStatusException(
              HttpStatus.CONFLICT,
              "No fue posible actualizar el usuario debido a una restricción de integridad.",
              e);
    }
  }

  public void deleteUsuario(Integer id) {
    // se valido el identificador antes de consultar porque un valor nulo o menor a uno causaba un error interno en lugar de una peticion invalida
    validarId(id);
    // se valido que solo el propietario de la cuenta o un administrador pueda eliminar este perfil
    SecurityUtils.requireAdminOrOwner(id);

    Usuario usuario = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado."));

    // se cambio la validacion de pedidos asociados para usar una consulta de existencia porque traer toda la lista de pedidos consumia memoria innecesaria
    if (pedidoRepository.existsByUsuario_Id(id)) {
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
   * @throws ResponseStatusException si el objeto recibido es null,
   *         el correo ya está registrado o hay una violación de las
   *         restricciones de integridad de la base de datos
   */
  // se quitaron las anotaciones web de este metodo porque la validacion del cuerpo corresponde al controlador y no a la capa de servicio
  public UsuarioResponseDTO addUsuario(UsuarioRequestDTO input) {
    // se cambio la excepcion cuando los datos llegan nulos para devolver un error de peticion invalida igual que en los demas servicios
    if (input == null) {
      throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
              "Los datos del usuario son obligatorios.");
    }

    // se normalizo el correo antes de verificar si ya existe porque antes se consultaba con espacios o mayusculas y se colaban correos duplicados
    String correoNormalizado = input.correo().trim().toLowerCase();

    if (repository.existsByCorreoIgnoreCase(correoNormalizado)) {
      throw new ResponseStatusException(
              HttpStatus.CONFLICT,
              "El correo ya está registrado.");
    }

    try {
      Usuario usuario = new Usuario();

      usuario.setNombre(input.nombre().trim());
      usuario.setApellido(input.apellido().trim());
      usuario.setCorreo(correoNormalizado);
      // se activo el cifrado de contrasenas con bcrypt para proteger las credenciales en la base de datos
      usuario.setContrasena(passwordEncoder.encode(input.contrasena()));
      usuario.setTelefono(input.telefono().trim());
      usuario.setDireccion(input.direccion().trim());
      // se aseguro el rol administrador en falso porque solo debe cambiarse mediante consulta directa en mysql
      usuario.setIsAdmin(false);

      Usuario guardado = repository.save(usuario);

      return toResponseDTO(guardado);
    } catch (DataIntegrityViolationException e) {
      throw new ResponseStatusException(
              HttpStatus.CONFLICT,
              "No fue posible registrar el usuario debido a una restricción de integridad",
              e);
    }
  }

  // se agrego este metodo auxiliar para validar identificadores nulos o menores a uno de forma uniforme en todas las operaciones
  private void validarId(Integer id) {
    if (id == null || id <= 0) {
      throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
              "El id del usuario es obligatorio y debe ser mayor a cero.");
    }
  }

  // se extrajo la conversion a dto de respuesta en un metodo auxiliar para evitar repetir la misma construccion en cada operacion
  private UsuarioResponseDTO toResponseDTO(Usuario usuario) {
    return new UsuarioResponseDTO(
            usuario.getId(),
            usuario.getNombre(),
            usuario.getApellido(),
            usuario.getCorreo(),
            usuario.getTelefono(),
            usuario.getDireccion(),
            usuario.getIsAdmin());
  }
}
