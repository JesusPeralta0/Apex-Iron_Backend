package com.apexiron.ecommerce.controller;

import java.util.List;

// reemplace el import con asterisco por imports explicitos para mantener el mismo estilo que el resto de controladores
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.apexiron.ecommerce.dto.DetallePedidoRequestDTO;
import com.apexiron.ecommerce.dto.DetallePedidoResponseDTO;
import com.apexiron.ecommerce.service.DetallePedidoService;

@RestController
@RequestMapping("/api/detalles-pedido")
public class DetallePedidoController {

    private final DetallePedidoService service;

    public DetallePedidoController(DetallePedidoService service) {
        this.service = service;
    }

    // agregue el endpoint raiz get para poder listar todos los detalles de pedido registrados
    @GetMapping
    public List<DetallePedidoResponseDTO> listarTodos() {
        return service.listarTodos();
    }

    // agregue el nombre explicito en pathvariable porque en spring moderno puede fallar si se compila sin parametros de compilador
    @GetMapping("/{id}")
    public DetallePedidoResponseDTO obtener(@PathVariable("id") Integer id) {
        return service.buscarPorId(id);
    }

    // agregue el nombre explicito en pathvariable para mantener consistencia con pedidocontroller y evitar errores de resolucion
    @GetMapping("/pedido/{idPedido}")
    public List<DetallePedidoResponseDTO> porPedido(@PathVariable("idPedido") Integer idPedido) {
        return service.listarPorPedido(idPedido);
    }

    // agregue el nombre explicito en pathvariable para evitar depender de las banderas del compilador al resolver idproducto
    @GetMapping("/producto/{idProducto}")
    public List<DetallePedidoResponseDTO> porProducto(@PathVariable("idProducto") Integer idProducto) {
        return service.listarPorProducto(idProducto);
    }

    // agregue el endpoint post con codigo 201 para registrar nuevos detalles en un pedido usando el dto de entrada
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DetallePedidoResponseDTO crear(@RequestBody DetallePedidoRequestDTO request) {
        return service.crear(request);
    }

    // agregue el endpoint patch para modificar solo la cantidad de un detalle y ajustar su subtotal y stock
    @PatchMapping("/{id}/cantidad")
    public DetallePedidoResponseDTO actualizarCantidad(
            @PathVariable("id") Integer id,
            @RequestParam("cantidad") Integer cantidad) {
        return service.actualizarCantidad(id, cantidad);
    }

    // agregue el endpoint delete con codigo 204 para eliminar un detalle y restaurar el inventario del producto
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Integer id) {
        service.eliminar(id);
    }
}
