package com.apexiron.ecommerce.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.apexiron.ecommerce.dto.DetallePedidoRequestDTO;
import com.apexiron.ecommerce.dto.DetallePedidoResponseDTO;
import com.apexiron.ecommerce.model.DetallePedido;
import com.apexiron.ecommerce.model.Pedido;
import com.apexiron.ecommerce.model.Producto;
import com.apexiron.ecommerce.repository.DetallePedidoRepository;
import com.apexiron.ecommerce.repository.PedidoRepository;
import com.apexiron.ecommerce.repository.ProductoRepository;
import com.apexiron.ecommerce.security.SecurityUtils;

@Service
// puse transactional a nivel de clase para asegurar que los cambios en detalle y stock se guarden juntos o se reviertan si falla algo
@Transactional
public class DetallePedidoServiceImpl implements DetallePedidoService {

    private final DetallePedidoRepository repository;
    // inyecte los repositorios de pedido y producto porque necesito validar que existan y actualizar el stock desde el servicio
    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;

    public DetallePedidoServiceImpl(
            DetallePedidoRepository repository,
            PedidoRepository pedidoRepository,
            ProductoRepository productoRepository) {
        this.repository = repository;
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
    }

    // agregue listar todos para poder consultar todos los detalles registrados desde el controlador
    @Override
    @Transactional(readOnly = true)
    public List<DetallePedidoResponseDTO> listarTodos() {
        return repository.findAll().stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DetallePedidoResponseDTO buscarPorId(Integer id) {
        // valide el id antes de consultar porque pasar un valor nulo o invalido provocaba un error interno 500 en lugar de 400
        validarId(id, "El id del detalle es obligatorio y debe ser mayor a cero");
        // cambie runtimeexception por responsestatusexception para devolver 404 cuando el detalle no existe en vez de 500
        DetallePedido d = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Detalle no encontrado: " + id));
        // se valido que el detalle pertenezca al usuario autenticado o que sea un administrador quien consulta
        validarPropietarioDePedido(d.getPedido());
        return toDTO(d);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DetallePedidoResponseDTO> listarPorPedido(Integer idPedido) {
        // agregue validacion del id de pedido para rechazar valores nulos o no positivos con codigo 400
        validarId(idPedido, "El id del pedido es obligatorio y debe ser mayor a cero");
        // se verifico la propiedad del pedido cuando hay sesion activa para evitar que un usuario consulte detalles ajenos
        if (SecurityUtils.getCurrentUser().isPresent()) {
            Pedido pedido = pedidoRepository.findById(idPedido)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Pedido no encontrado: " + idPedido));
            validarPropietarioDePedido(pedido);
        }
        return repository.findByPedidoIdPedido(idPedido).stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DetallePedidoResponseDTO> listarPorProducto(Integer idProducto) {
        // agregue validacion del id de producto para evitar consultas con parametros invalidos
        validarId(idProducto, "El id del producto es obligatorio y debe ser mayor a cero");
        return repository.findByProductoId(idProducto).stream().map(this::toDTO).toList();
    }

    // implemente crear para validar pedido y producto, tomar el precio real del catalogo, calcular subtotal y descontar stock
    @Override
    public DetallePedidoResponseDTO crear(DetallePedidoRequestDTO request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del detalle son obligatorios");
        }
        validarId(request.getIdPedido(), "El id del pedido es obligatorio y debe ser mayor a cero");
        validarId(request.getIdProducto(), "El id del producto es obligatorio y debe ser mayor a cero");
        validarCantidad(request.getCantidad());

        // verifique que el pedido exista para no guardar referencias rotas y devolver 404 si no se encuentra
        Pedido pedido = pedidoRepository.findById(request.getIdPedido())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pedido no encontrado: " + request.getIdPedido()));
        // se valido que un usuario normal solo agregue detalles a sus propios pedidos
        validarPropietarioDePedido(pedido);

        // verifique que el producto exista para poder leer su precio actual y controlar su inventario
        Producto producto = productoRepository.findById(request.getIdProducto())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Producto no encontrado: " + request.getIdProducto()));

        if (producto.getPrecio() == null || producto.getPrecio().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El producto no tiene un precio valido");
        }

        // valide el stock disponible para devolver 409 conflicto cuando el cliente pide mas unidades de las que hay
        int stockDisponible = producto.getStock() != null ? producto.getStock() : 0;
        if (stockDisponible < request.getCantidad()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Stock insuficiente para el producto solicitado");
        }

        // desconte el stock del producto antes de guardar el detalle para mantener el inventario consistente
        producto.setStock(stockDisponible - request.getCantidad());
        productoRepository.save(producto);

        // tome el precio unitario directo del producto y calcule el subtotal en el servidor para evitar manipulacion desde el cliente
        BigDecimal precioUnitario = producto.getPrecio().setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = precioUnitario
                .multiply(BigDecimal.valueOf(request.getCantidad()))
                .setScale(2, RoundingMode.HALF_UP);

        DetallePedido nuevoDetalle = new DetallePedido();
        nuevoDetalle.setPedido(pedido);
        nuevoDetalle.setProducto(producto);
        nuevoDetalle.setCantidad(request.getCantidad());
        nuevoDetalle.setPrecioUnitario(precioUnitario);
        nuevoDetalle.setSubtotal(subtotal);

        DetallePedido guardado = repository.save(nuevoDetalle);
        return toDTO(guardado);
    }

    // implemente actualizarcantidad para ajustar solo la diferencia de stock y recalcular el subtotal del detalle
    @Override
    public DetallePedidoResponseDTO actualizarCantidad(Integer idDetalle, Integer nuevaCantidad) {
        validarId(idDetalle, "El id del detalle es obligatorio y debe ser mayor a cero");
        validarCantidad(nuevaCantidad);

        DetallePedido detalle = repository.findById(idDetalle)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Detalle no encontrado: " + idDetalle));
        // se valido que solo el propietario del pedido o un administrador pueda modificar la cantidad
        validarPropietarioDePedido(detalle.getPedido());

        Producto producto = detalle.getProducto();
        if (producto == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Producto asociado no encontrado para el detalle: " + idDetalle);
        }

        // calcule la diferencia respecto a la cantidad anterior para saber si debo descontar o regresar stock
        int cantidadAnterior = detalle.getCantidad() != null ? detalle.getCantidad() : 0;
        int diferencia = nuevaCantidad - cantidadAnterior;
        int stockDisponible = producto.getStock() != null ? producto.getStock() : 0;

        if (diferencia > 0) {
            if (stockDisponible < diferencia) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Stock insuficiente para aumentar la cantidad del detalle");
            }
            producto.setStock(stockDisponible - diferencia);
            productoRepository.save(producto);
        } else if (diferencia < 0) {
            producto.setStock(stockDisponible + Math.abs(diferencia));
            productoRepository.save(producto);
        }

        // conserve el precio unitario registrado en el detalle y recalcule el subtotal con la nueva cantidad
        BigDecimal precioBase = detalle.getPrecioUnitario() != null
                ? detalle.getPrecioUnitario()
                : producto.getPrecio();
        if (precioBase == null || precioBase.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El detalle no tiene un precio unitario valido");
        }

        BigDecimal precioUnitario = precioBase.setScale(2, RoundingMode.HALF_UP);
        BigDecimal nuevoSubtotal = precioUnitario
                .multiply(BigDecimal.valueOf(nuevaCantidad))
                .setScale(2, RoundingMode.HALF_UP);

        detalle.setCantidad(nuevaCantidad);
        detalle.setPrecioUnitario(precioUnitario);
        detalle.setSubtotal(nuevoSubtotal);

        DetallePedido actualizado = repository.save(detalle);
        return toDTO(actualizado);
    }

    // implemente eliminar para restaurar el stock del producto al quitar un detalle del pedido
    @Override
    public void eliminar(Integer idDetalle) {
        validarId(idDetalle, "El id del detalle es obligatorio y debe ser mayor a cero");

        DetallePedido detalle = repository.findById(idDetalle)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Detalle no encontrado: " + idDetalle));
        // se valido que solo el propietario del pedido o un administrador pueda eliminar el detalle
        validarPropietarioDePedido(detalle.getPedido());

        // regrese al inventario las unidades del detalle eliminado para no perder stock disponible
        Producto producto = detalle.getProducto();
        if (producto != null && detalle.getCantidad() != null && detalle.getCantidad() > 0) {
            int stockActual = producto.getStock() != null ? producto.getStock() : 0;
            producto.setStock(stockActual + detalle.getCantidad());
            productoRepository.save(producto);
        }

        repository.delete(detalle);
    }

    // cree esta validacion auxiliar para no repetir comprobaciones de ids nulos o menores a uno
    private void validarId(Integer id, String mensaje) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
        }
    }

    // se agrego este metodo auxiliar para verificar la propiedad del pedido asociado al detalle
    private void validarPropietarioDePedido(Pedido pedido) {
        Integer propietarioId = (pedido != null && pedido.getUsuario() != null)
                ? pedido.getUsuario().getId()
                : null;
        SecurityUtils.requireAdminOrOwner(propietarioId);
    }

    // cree esta validacion auxiliar para asegurar que toda cantidad solicitada sea positiva
    private void validarCantidad(Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La cantidad es obligatoria y debe ser mayor a cero");
        }
    }

    private DetallePedidoResponseDTO toDTO(DetallePedido d) {
        // protegi las relaciones contra valores nulos para evitar nullpointerexception en memoria o pruebas unitarias
        Integer idPedido = d.getPedido() != null ? d.getPedido().getIdPedido() : null;
        Integer idProducto = d.getProducto() != null ? d.getProducto().getIdProducto() : null;
        String nombreProducto = d.getProducto() != null ? d.getProducto().getNombre() : null;

        // use el constructor completo del dto para incluir tambien el nombre del producto de forma mas limpia
        return new DetallePedidoResponseDTO(
                d.getIdDetalle(),
                idPedido,
                idProducto,
                nombreProducto,
                d.getCantidad(),
                d.getPrecioUnitario(),
                d.getSubtotal()
        );
    }
}
